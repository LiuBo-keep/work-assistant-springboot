package com.work.assistant.config.ratelimit;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * 滑动窗口限流器。
 *
 * <p>以任意限流 key（如 {@code user:owner:/path} 或 {@code ip:1.2.3.4}）为粒度，
 * 在指定时间窗口内统计请求次数。相比固定窗口，滑动窗口能平滑窗口切换瞬间的
 * 突发流量（固定窗口在第 N 秒末与第 N+1 秒初可能各打满 limit，形成 2 倍突发）。
 *
 * <p>实现为单机内存版本，适用于当前单实例部署；未来若水平扩容，可替换为
 * Redis + Lua 实现，仅需保持 {@code tryAcquire} 语义一致。
 *
 * @author aidan.liu
 */
@Component
public class SlidingWindowRateLimiter {

  /**
   * key -> 该 key 在窗口内的请求时间戳队列（单调递增）。
   */
  private final ConcurrentHashMap<String, WindowEntry> windows = new ConcurrentHashMap<>();

  /**
   * 违规统计：key -> 违规聚合信息（超限次数、最后违规时间、最后违规接口）。
   *
   * <p>仅当 {@link #tryAcquire} 判定超限（返回 {@code false}）时累加，用于「异常账户/IP
   * 自动检测」。key 与限流 key 一致，聚合时按前缀解析出账户或 IP 维度。
   */
  private final ConcurrentHashMap<String, ViolationEntry> violations = new ConcurrentHashMap<>();

  /**
   * 尝试获取一个许可。
   *
   * @param key          限流 key
   * @param limit        窗口内允许的最大次数
   * @param windowMillis 窗口时长（毫秒）
   * @return {@code true} 表示放行；{@code false} 表示超限
   */
  public boolean tryAcquire(String key, int limit, long windowMillis) {
    long now = System.currentTimeMillis();

    WindowEntry entry = windows.computeIfAbsent(key, k -> new WindowEntry(windowMillis));

    synchronized (entry) {
      Deque<Long> deque = entry.getTimestamps();
      long threshold = now - windowMillis;

      // 剔除窗口外的旧时间戳
      while (!deque.isEmpty() && deque.peekFirst() != null && deque.peekFirst() < threshold) {
        deque.pollFirst();
      }

      if (deque.size() >= limit) {
        recordViolation(key, now);
        return false;
      }

      deque.addLast(now);
      entry.setLastAccessTime(now);
      return true;
    }
  }

  /**
   * 记录一次超限违规。
   */
  private void recordViolation(String key, long now) {
    ViolationEntry v = violations.computeIfAbsent(key, k -> new ViolationEntry());
    synchronized (v) {
      v.count++;
      v.lastViolationTime = now;
      v.path = extractPath(key);
    }
  }

  /**
   * 获取全部违规统计（用于异常检测）。
   */
  public List<ViolationSnapshot> getViolations() {
    List<ViolationSnapshot> result = new ArrayList<>();
    for (Map.Entry<String, ViolationEntry> e : violations.entrySet()) {
      ViolationEntry v = e.getValue();
      synchronized (v) {
        result.add(new ViolationSnapshot(e.getKey(), v.count, v.lastViolationTime, v.path));
      }
    }
    return result;
  }

  /**
   * 清空违规统计（供异常页面手动「清除统计」时调用）。
   */
  public void clearViolations() {
    violations.clear();
  }

  /**
   * 从限流 key 中解析出接口路径。key 形如：
   * {@code ratelimit:user:alice:/api/v1/password/list} 或 {@code ratelimit:ip:1.2.3.4}。
   */
  private String extractPath(String key) {
    int idx = key.indexOf('/');
    return idx >= 0 ? key.substring(idx) : null;
  }

  /**
   * 清理长时间无访问的 key，防止内存泄漏。由定时任务周期调用。
   *
   * @param expireMillis 超过该时长未访问即视为过期
   */
  public void cleanExpired(long expireMillis) {
    long now = System.currentTimeMillis();
    for (Map.Entry<String, WindowEntry> entry : windows.entrySet()) {
      if (now - entry.getValue().getLastAccessTime() > expireMillis) {
        windows.remove(entry.getKey(), entry.getValue());
      }
    }
  }

  /**
   * 当前缓存的 key 数量，用于监控/日志。
   */
  public int currentKeyCount() {
    return windows.size();
  }

  /**
   * 单个 key 的滑动窗口条目。
   */
  private static final class WindowEntry {

    private final long windowMillis;
    private final Deque<Long> timestamps = new ArrayDeque<>();
    private volatile long lastAccessTime = System.currentTimeMillis();

    WindowEntry(long windowMillis) {
      this.windowMillis = windowMillis;
    }

    Deque<Long> getTimestamps() {
      return timestamps;
    }

    long getLastAccessTime() {
      return lastAccessTime;
    }

    void setLastAccessTime(long lastAccessTime) {
      this.lastAccessTime = lastAccessTime;
    }

    @SuppressWarnings("unused")
    long getWindowMillis() {
      return windowMillis;
    }
  }

  /**
   * 单个 key 的违规聚合信息（线程安全，synchronized 保护）。
   */
  private static final class ViolationEntry {

    private long count = 0;
    private long lastViolationTime = 0;
    private String path;
  }

  /**
   * 违规统计快照（对外只读视图）。
   */
  public static final class ViolationSnapshot {

    private final String key;
    private final long count;
    private final long lastViolationTime;
    private final String path;

    ViolationSnapshot(String key, long count, long lastViolationTime, String path) {
      this.key = key;
      this.count = count;
      this.lastViolationTime = lastViolationTime;
      this.path = path;
    }

    public String getKey() {
      return key;
    }

    public long getCount() {
      return count;
    }

    public long getLastViolationTime() {
      return lastViolationTime;
    }

    public String getPath() {
      return path;
    }
  }
}
