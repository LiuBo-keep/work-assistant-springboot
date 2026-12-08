package com.work.assistant.biz.monitor.service;

import com.work.assistant.biz.monitor.metadata.AbnormalTargetResponse;
import com.work.assistant.biz.monitor.metadata.RateLimitBlockResponse;
import com.work.assistant.biz.monitor.metadata.RateLimitBlockSaveRequest;
import com.work.assistant.biz.monitor.model.RateLimitBlock;
import com.work.assistant.biz.monitor.repository.RateLimitBlockRepository;
import com.work.assistant.config.ratelimit.SlidingWindowRateLimiter;
import com.work.assistant.config.ratelimit.SlidingWindowRateLimiter.ViolationSnapshot;
import jakarta.annotation.PostConstruct;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 限流黑名单服务。
 *
 * <p>黑名单支持按「账户（USER）」或「IP（IP）」两种维度拉黑/解除。为满足限流拦截器
 * 高并发实时判定，本服务维护一份内存缓存（key = {@code targetType + ":" + targetValue}），
 * 拦截器直接命中缓存即可拒绝，无需每次请求访问数据库。数据仍持久化到数据库，
 * 缓存仅在写操作后增量更新、启动时全量加载，保证一致性与性能。
 *
 * @author work-assistant
 */
@Slf4j
@Service
public class RateLimitBlockService {

  private static final DateTimeFormatter DATE_TIME_FORMATTER =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

  /**
   * 目标类型：账户。
   */
  public static final String TYPE_USER = "USER";

  /**
   * 目标类型：IP。
   */
  public static final String TYPE_IP = "IP";

  private final RateLimitBlockRepository repository;

  private final SlidingWindowRateLimiter slidingWindowRateLimiter;

  /**
   * 生效黑名单内存缓存。key = targetType + ":" + targetValue。
   */
  private final ConcurrentHashMap<String, Boolean> blockCache = new ConcurrentHashMap<>();

  public RateLimitBlockService(RateLimitBlockRepository repository,
                               SlidingWindowRateLimiter slidingWindowRateLimiter) {
    this.repository = repository;
    this.slidingWindowRateLimiter = slidingWindowRateLimiter;
  }

  /**
   * 启动时全量加载生效黑名单到内存缓存。
   */
  @PostConstruct
  public void init() {
    // 脏数据自愈：修正历史遗留的带冒号/空白的 targetValue（如 "aidan:" -> "aidan"）
    List<RateLimitBlock> dirty = repository.findAll();
    boolean fixed = false;
    for (RateLimitBlock b : dirty) {
      String normalized = normalizeValue(b.getTargetValue());
      if (normalized != null && !normalized.equals(b.getTargetValue())) {
        b.setTargetValue(normalized);
        repository.save(b);
        fixed = true;
      }
    }
    if (fixed) {
      log.info("rate limit blocklist: normalized dirty target value(s)");
    }

    List<RateLimitBlock> all = repository.findByTargetTypeAndEnabledTrue(TYPE_USER);
    all.addAll(repository.findByTargetTypeAndEnabledTrue(TYPE_IP));
    for (RateLimitBlock b : all) {
      blockCache.put(cacheKey(b.getTargetType(), normalizeValue(b.getTargetValue())), Boolean.TRUE);
    }
    log.info("rate limit blocklist loaded: {} entries", blockCache.size());
  }

  /**
   * 判断指定账户是否被拉黑（供限流拦截器调用，内存缓存判定）。
   */
  public boolean isUserBlocked(String owner) {
    return owner != null && blockCache.containsKey(cacheKey(TYPE_USER, normalizeValue(owner)));
  }

  /**
   * 判断指定 IP 是否被拉黑（供限流拦截器调用，内存缓存判定）。
   */
  public boolean isIpBlocked(String ip) {
    return ip != null && blockCache.containsKey(cacheKey(TYPE_IP, normalizeValue(ip)));
  }

  /**
   * 查询全部黑名单条目（按创建时间倒序）。
   */
  public List<RateLimitBlockResponse> list() {
    return repository.findAllByOrderByCreatedAtDesc().stream()
        .map(this::toResponse)
        .toList();
  }

  /**
   * 自动检测异常目标（频繁触发限流的账户/IP）。
   *
   * <p>基于 {@link SlidingWindowRateLimiter} 累积的违规统计，将限流 key 聚合为
   * 账户（{@code ratelimit:user:owner:path}）与 IP（{@code ratelimit:ip:ip} /
   * {@code ratelimit:login:ip}）两个维度，按违规次数倒序返回。
   *
   * @return 异常目标列表（不含 global 维度的全局限流）
   */
  public List<AbnormalTargetResponse> listAbnormal() {
    // targetValue -> 聚合统计
    Map<String, AbnormalAggregate> users = new HashMap<>();
    Map<String, AbnormalAggregate> ips = new HashMap<>();

    for (ViolationSnapshot v : slidingWindowRateLimiter.getViolations()) {
      String key = v.getKey();
      if (key.startsWith("ratelimit:user:")) {
        // ratelimit:user:{owner}:{path}
        String rest = key.substring("ratelimit:user:".length());
        int idx = rest.indexOf('/');
        String owner = idx >= 0 ? rest.substring(0, idx) : rest;
        // owner 后紧跟一个 ':' 才到 path，需去掉末尾冒号（如 "aidan:" -> "aidan"）
        if (owner.endsWith(":")) {
          owner = owner.substring(0, owner.length() - 1);
        }
        merge(users, owner, v);
      } else if (key.startsWith("ratelimit:ip:")) {
        String ip = key.substring("ratelimit:ip:".length());
        merge(ips, ip, v);
      } else if (key.startsWith("ratelimit:login:")) {
        // 登录爆破，key = ratelimit:login:{ip}
        String ip = key.substring("ratelimit:login:".length());
        merge(ips, ip, v);
      }
      // ratelimit:global:* 忽略（全局总量限流，无具体账户/IP）
    }

    List<AbnormalTargetResponse> result = new ArrayList<>();
    users.forEach((owner, agg) ->
        result.add(build(TYPE_USER, owner, agg)));
    ips.forEach((ip, agg) ->
        result.add(build(TYPE_IP, ip, agg)));

    result.sort(Comparator.comparingLong(AbnormalTargetResponse::getViolationCount).reversed());
    return result;
  }

  /**
   * 清除违规统计（异常页面手动「清除统计」时调用）。
   */
  public void clearAbnormalStats() {
    slidingWindowRateLimiter.clearViolations();
  }

  private void merge(Map<String, AbnormalAggregate> map, String target, ViolationSnapshot v) {
    AbnormalAggregate agg = map.computeIfAbsent(target, k -> new AbnormalAggregate());
    agg.count += v.getCount();
    if (v.getLastViolationTime() > agg.lastViolationTime) {
      agg.lastViolationTime = v.getLastViolationTime();
    }
    if (v.getPath() != null) {
      agg.path = v.getPath();
    }
  }

  private AbnormalTargetResponse build(String type, String target, AbnormalAggregate agg) {
    return AbnormalTargetResponse.builder()
        .targetType(type)
        .targetValue(target)
        .violationCount(agg.count)
        .lastViolationTime(agg.lastViolationTime)
        .lastPath(agg.path)
        .blocked(TYPE_USER.equals(type) ? isUserBlocked(target) : isIpBlocked(target))
        .build();
  }

  /**
   * 异常目标聚合临时结构。
   */
  private static final class AbnormalAggregate {
    private long count = 0;
    private long lastViolationTime = 0;
    private String path;
  }

  /**
   * 拉黑或解除拉黑。
   *
   * <p>{@code enabled=false} 即解除拉黑。新增或修改后同步更新内存缓存。
   */
  @Transactional(rollbackOn = Exception.class)
  public RateLimitBlockResponse save(RateLimitBlockSaveRequest request, String operator) {
    String targetType = normalizeType(request.getTargetType());
    String targetValue = normalizeValue(request.getTargetValue());
    if (targetValue == null || targetValue.isBlank()) {
      throw new IllegalArgumentException("目标值不能为空");
    }

    RateLimitBlock block;
    boolean creating = request.getId() == null || request.getId().isBlank();
    if (creating) {
      block = new RateLimitBlock();
      block.setTargetType(targetType);
      block.setTargetValue(targetValue);
      block.setOperator(operator);
      block.setCreatedAt(LocalDateTime.now());
    } else {
      block = repository.findById(request.getId())
          .orElseThrow(() -> new IllegalArgumentException("黑名单条目不存在"));
      // 类型与目标值不允许修改，仅允许改原因与生效状态
    }

    block.setReason(request.getReason());
    block.setEnabled(request.getEnabled() == null ? Boolean.TRUE : request.getEnabled());
    block.setUpdatedAt(LocalDateTime.now());

    RateLimitBlock saved = repository.save(block);

    // 同步内存缓存
    updateCache(saved);

    return toResponse(saved);
  }

  /**
   * 删除黑名单条目（物理删除，等价于解除拉黑）。
   */
  @Transactional(rollbackOn = Exception.class)
  public void delete(String id) {
    if (id == null || id.isBlank()) {
      return;
    }
    repository.findById(id).ifPresent(block -> {
      repository.delete(block);
      blockCache.remove(cacheKey(block.getTargetType(), block.getTargetValue()));
    });
  }

  private void updateCache(RateLimitBlock block) {
    String key = cacheKey(block.getTargetType(), normalizeValue(block.getTargetValue()));
    if (Boolean.TRUE.equals(block.getEnabled())) {
      blockCache.put(key, Boolean.TRUE);
    } else {
      blockCache.remove(key);
    }
  }

  /**
   * 归一化目标值：去除首尾空白与末尾多余冒号（历史脏数据如 "aidan:" 自愈为 "aidan"）。
   */
  private String normalizeValue(String value) {
    if (value == null) {
      return null;
    }
    String v = value.trim();
    while (v.endsWith(":")) {
      v = v.substring(0, v.length() - 1);
    }
    return v;
  }

  private String normalizeType(String targetType) {
    if (targetType == null || targetType.isBlank()) {
      throw new IllegalArgumentException("目标类型不能为空");
    }
    String type = targetType.trim().toUpperCase();
    if (!TYPE_USER.equals(type) && !TYPE_IP.equals(type)) {
      throw new IllegalArgumentException("目标类型仅支持 USER 或 IP");
    }
    return type;
  }

  private String cacheKey(String targetType, String targetValue) {
    return targetType + ":" + targetValue;
  }

  private RateLimitBlockResponse toResponse(RateLimitBlock block) {
    RateLimitBlockResponse resp = new RateLimitBlockResponse();
    resp.setId(block.getId());
    resp.setTargetType(block.getTargetType());
    resp.setTargetValue(block.getTargetValue());
    resp.setReason(block.getReason());
    resp.setEnabled(block.getEnabled());
    resp.setOperator(block.getOperator());
    resp.setCreatedAt(format(block.getCreatedAt()));
    resp.setUpdatedAt(format(block.getUpdatedAt()));
    return resp;
  }

  private String format(LocalDateTime time) {
    return time == null ? null : DATE_TIME_FORMATTER.format(time);
  }

  /**
   * 当前缓存中的生效黑名单数量（用于日志/监控）。
   */
  public Set<Map.Entry<String, Boolean>> cacheEntries() {
    return blockCache.entrySet();
  }
}
