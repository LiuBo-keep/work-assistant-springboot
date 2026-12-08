package com.work.assistant.biz.reminder.service;

import com.work.assistant.biz.reminder.metadata.ReminderResponse;
import com.work.assistant.biz.reminder.metadata.ReminderSaveRequest;
import com.work.assistant.biz.reminder.model.Reminder;
import com.work.assistant.biz.reminder.repository.ReminderRepository;
import jakarta.transaction.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * 定时提醒服务。
 *
 * <p>负责提醒的增删改查、启停与「下一次触发时间」的计算。
 *
 * <p>下一次触发时间（{@link #nextFireAt(Reminder)}）计算规则：
 * <ul>
 *   <li>{@code once}：直接返回 {@code remindAt}；</li>
 *   <li>{@code daily}：返回今天或明天的 {@code triggerTime}（今天时刻已过则顺延到明天）；</li>
 *   <li>{@code weekly}：在 {@code weekdays} 中找下一个未过的星期，返回其 {@code triggerTime}。</li>
 * </ul>
 *
 * @author work-assistant
 */
@Service
public class ReminderService {

  /**
   * 触发时间解析器（HH:mm）。
   */
  private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

  /**
   * 日期时间解析器（兼容前端 value-format 与 ISO-8601）。
   */
  private static final DateTimeFormatter DATE_TIME_FORMATTER =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

  private final ReminderRepository repository;

  public ReminderService(ReminderRepository repository) {
    this.repository = repository;
  }

  /**
   * 查询当前用户的全部提醒。
   */
  public List<ReminderResponse> list(String owner) {
    return repository.findByOwnerOrderByCreatedAtDesc(owner).stream()
        .map(this::toResponse)
        .toList();
  }

  /**
   * 新增或修改提醒。
   */
  @Transactional(rollbackOn = Exception.class)
  public ReminderResponse save(ReminderSaveRequest request, String owner) {
    Reminder reminder;
    boolean creating = isBlank(request.getId());
    if (creating) {
      reminder = new Reminder();
      reminder.setOwner(owner);
      reminder.setEnabled(true);
      reminder.setCreatedAt(LocalDateTime.now());
    } else {
      reminder = repository.findById(request.getId())
          .filter(r -> owner.equals(r.getOwner()))
          .orElseThrow(() -> new IllegalArgumentException("提醒不存在或无权访问"));
    }
    apply(request, reminder);
    reminder.setUpdatedAt(LocalDateTime.now());
    return toResponse(repository.save(reminder));
  }

  /**
   * 删除提醒。
   */
  @Transactional(rollbackOn = Exception.class)
  public void delete(String id, String owner) {
    if (isBlank(id)) {
      return;
    }
    repository.findById(id)
        .filter(r -> owner.equals(r.getOwner()))
        .ifPresent(repository::delete);
  }

  /**
   * 按 id 查询属于指定用户的提醒（供测试推送等场景使用）。
   */
  public Reminder findByIdForOwner(String id, String owner) {
    if (isBlank(id) || isBlank(owner)) {
      return null;
    }
    return repository.findById(id)
        .filter(r -> owner.equals(r.getOwner()))
        .orElse(null);
  }

  /**
   * 切换启用状态，返回切换后的提醒。
   */
  @Transactional(rollbackOn = Exception.class)
  public ReminderResponse toggle(String id, String owner) {
    Reminder reminder = repository.findById(id)
        .filter(r -> owner.equals(r.getOwner()))
        .orElseThrow(() -> new IllegalArgumentException("提醒不存在或无权访问"));
    reminder.setEnabled(!Boolean.TRUE.equals(reminder.getEnabled()));
    reminder.setUpdatedAt(LocalDateTime.now());
    return toResponse(repository.save(reminder));
  }

  /**
   * 计算下一次触发时间。
   *
   * @param reminder 提醒实体
   * @return 下一次触发时间；无法计算（数据不完整）时返回 {@code null}
   */
  public LocalDateTime nextFireAt(Reminder reminder) {
    if (reminder == null) {
      return null;
    }
    switch (reminder.getRepeatType() == null ? "" : reminder.getRepeatType()) {
      case "once" -> {
        return reminder.getRemindAt();
      }
      case "daily" -> {
        return nextDaily(LocalDateTime.now(), reminder.getTriggerTime());
      }
      case "weekly" -> {
        return nextWeekly(LocalDateTime.now(), reminder.getTriggerTime(), parseWeekdays(reminder));
      }
      default -> {
        return null;
      }
    }
  }

  /**
   * 每天：今天或明天的 triggerTime。
   */
  private LocalDateTime nextDaily(LocalDateTime now, String triggerTime) {
    LocalTime time = parseTime(triggerTime);
    if (time == null) {
      return null;
    }
    LocalDate today = now.toLocalDate();
    LocalDateTime todayAt = today.atTime(time);
    if (todayAt.isAfter(now)) {
      return todayAt;
    }
    return today.plusDays(1).atTime(time);
  }

  /**
   * 每周：在 weekdays 中找下一个未过的时间点。
   */
  private LocalDateTime nextWeekly(LocalDateTime now, String triggerTime, List<Integer> weekdays) {
    LocalTime time = parseTime(triggerTime);
    if (time == null || weekdays == null || weekdays.isEmpty()) {
      return null;
    }
    LocalDate date = now.toLocalDate();
    // 最多向后找 8 天，必然命中或数据异常。
    for (int i = 0; i < 8; i++) {
      LocalDate candidate = date.plusDays(i);
      int dayOfWeek = candidate.getDayOfWeek().getValue() % 7; // 转 0=周日 .. 6=周六
      if (!weekdays.contains(dayOfWeek)) {
        continue;
      }
      LocalDateTime candidateAt = candidate.atTime(time);
      if (candidateAt.isAfter(now)) {
        return candidateAt;
      }
    }
    return null;
  }

  /**
   * 实体 → 响应。
   */
  private ReminderResponse toResponse(Reminder reminder) {
    ReminderResponse response = new ReminderResponse();
    response.setId(reminder.getId());
    response.setTitle(reminder.getTitle());
    response.setDescription(reminder.getDescription());
    response.setCategory(reminder.getCategory());
    response.setRepeatType(reminder.getRepeatType());
    response.setWeekdays(parseWeekdays(reminder));
    response.setTriggerTime(reminder.getTriggerTime());
    response.setNotifyChannel(reminder.getNotifyChannel());
    response.setEnabled(reminder.getEnabled());
    LocalDateTime next = nextFireAt(reminder);
    response.setNextFireAt(next == null ? null : next.format(DATE_TIME_FORMATTER));
    if (reminder.getUpdatedAt() != null) {
      response.setUpdatedAt(reminder.getUpdatedAt().format(DATE_TIME_FORMATTER));
    }
    return response;
  }

  /**
   * 将请求字段写入实体（最小化：仅写入非空字段）。
   */
  private void apply(ReminderSaveRequest request, Reminder reminder) {
    if (isBlank(request.getTitle())) {
      throw new IllegalArgumentException("提醒标题不能为空");
    }
    String repeatType = defaultRepeatType(request.getRepeatType());
    if (!"once".equals(repeatType) && !"daily".equals(repeatType) && !"weekly".equals(repeatType)) {
      throw new IllegalArgumentException("非法的重复方式: " + repeatType);
    }

    reminder.setTitle(request.getTitle().trim());
    reminder.setDescription(request.getDescription());
    reminder.setCategory(defaultString(request.getCategory(), "other"));
    reminder.setRepeatType(repeatType);
    reminder.setNotifyChannel(defaultString(request.getNotifyChannel(), "WEB"));

    switch (repeatType) {
      case "once" -> {
        LocalDateTime remindAt = parseDateTime(request.getRemindAt());
        if (remindAt == null) {
          throw new IllegalArgumentException("请选择提醒时间");
        }
        reminder.setRemindAt(remindAt);
        reminder.setTriggerTime(null);
        reminder.setWeekdays(null);
      }
      case "daily" -> {
        if (isBlank(request.getTriggerTime())) {
          throw new IllegalArgumentException("请选择提醒时刻");
        }
        reminder.setTriggerTime(request.getTriggerTime().trim());
        reminder.setRemindAt(null);
        reminder.setWeekdays(null);
      }
      case "weekly" -> {
        if (isBlank(request.getTriggerTime())) {
          throw new IllegalArgumentException("请选择提醒时刻");
        }
        List<Integer> weekdays = request.getWeekdays();
        if (weekdays == null || weekdays.isEmpty()) {
          throw new IllegalArgumentException("请选择重复星期");
        }
        reminder.setTriggerTime(request.getTriggerTime().trim());
        reminder.setRemindAt(null);
        reminder.setWeekdays(weekdays.stream()
            .filter(d -> d != null && d >= 0 && d <= 6)
            .distinct()
            .sorted()
            .map(String::valueOf)
            .collect(Collectors.joining(",")));
      }
      default -> {
        // 已在上方校验，不会到达。
      }
    }
  }

  /**
   * 解析星期存储字段（逗号分隔的 0-6）为整数列表。
   */
  private List<Integer> parseWeekdays(Reminder reminder) {
    String raw = reminder.getWeekdays();
    if (raw == null || raw.trim().isEmpty()) {
      return new ArrayList<>();
    }
    List<Integer> result = new ArrayList<>();
    for (String part : raw.split(",")) {
      try {
        result.add(Integer.parseInt(part.trim()));
      } catch (NumberFormatException ignored) {
        // 忽略非法片段
      }
    }
    return result;
  }

  private LocalTime parseTime(String time) {
    if (isBlank(time)) {
      return null;
    }
    try {
      return LocalTime.parse(time.trim(), TIME_FORMATTER);
    } catch (Exception e) {
      return null;
    }
  }

  private LocalDateTime parseDateTime(String value) {
    if (isBlank(value)) {
      return null;
    }
    String trimmed = value.trim();
    try {
      // 优先按 ISO-8601 标准解析，其次按 yyyy-MM-dd'T'HH:mm:ss。
      return LocalDateTime.parse(trimmed);
    } catch (Exception e) {
      try {
        return LocalDateTime.parse(trimmed, DATE_TIME_FORMATTER);
      } catch (Exception e2) {
        return null;
      }
    }
  }

  private String defaultRepeatType(String repeatType) {
    return isBlank(repeatType) ? "once" : repeatType.trim();
  }

  private String defaultString(String value, String fallback) {
    return isBlank(value) ? fallback : value.trim();
  }

  private boolean isBlank(String value) {
    return value == null || value.trim().isEmpty();
  }
}
