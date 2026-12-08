package com.work.assistant.scheduled.reminder;

import com.work.assistant.biz.reminder.controller.ReminderController;
import com.work.assistant.biz.reminder.model.Reminder;
import com.work.assistant.biz.reminder.repository.ReminderRepository;
import com.work.assistant.biz.reminder.service.ReminderService;
import com.work.assistant.biz.reminder.service.ReminderSseRegistry;
import java.time.LocalDateTime;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 定时提醒扫描任务。
 *
 * <p>每分钟扫描一次到期的提醒：
 * <ul>
 *   <li>{@code once}：到达 {@code remindAt} 后推送一次，并自动停用；</li>
 *   <li>{@code daily}：每天到达 {@code triggerTime} 时推送（按 lastFiredAt 去重，避免同一分钟重复触发）；</li>
 *   <li>{@code weekly}：每周所选星期到达 {@code triggerTime} 时推送（同样按 lastFiredAt 去重）。</li>
 * </ul>
 *
 * <p>推送成功后更新 {@code lastFiredAt}，用于去重与 once 停用判定。
 *
 * @author work-assistant
 */
@Slf4j
@Component
public class ReminderScanTask {

  private final ReminderRepository repository;
  private final ReminderService reminderService;
  private final ReminderSseRegistry sseRegistry;

  public ReminderScanTask(ReminderRepository repository,
                          ReminderService reminderService,
                          ReminderSseRegistry sseRegistry) {
    this.repository = repository;
    this.reminderService = reminderService;
    this.sseRegistry = sseRegistry;
  }

  /**
   * 每分钟扫描一次。
   */
  @Scheduled(cron = "0 * * * * *")
  public void scan() {
    try {
      LocalDateTime now = LocalDateTime.now();

      // 1. 一次性提醒
      for (Reminder reminder : repository.findDueOnceReminders(now)) {
        if (fire(reminder)) {
          // once 触发后自动停用，避免重复提醒。
          reminder.setEnabled(false);
          reminder.setLastFiredAt(now);
          reminder.setUpdatedAt(now);
          repository.save(reminder);
        }
      }

      // 2. 周期性提醒（daily/weekly）
      for (Reminder reminder : repository.findEnabledRecurringReminders()) {
        LocalDateTime next = reminderService.nextFireAt(reminder);
        if (next == null) {
          continue;
        }
        // 命中当前分钟，且未在本次触发过（lastFiredAt 早于本次触发时间）。
        if (isWithinMinute(now, next) && !alreadyFiredThisRound(reminder, next)) {
          if (fire(reminder)) {
            reminder.setLastFiredAt(now);
            reminder.setUpdatedAt(now);
            repository.save(reminder);
          }
        }
      }
    } catch (Exception e) {
      log.error("reminder scan task error", e);
    }
  }

  /**
   * 推送提醒并返回是否成功。
   */
  private boolean fire(Reminder reminder) {
    try {
      sseRegistry.send(reminder.getOwner(), ReminderController.buildSsePayload(reminder));
      return true;
    } catch (Exception e) {
      log.warn("fire reminder [{}] failed", reminder.getId(), e);
      return false;
    }
  }

  /**
   * 判断目标时间是否落在当前分钟窗口内。
   */
  private boolean isWithinMinute(LocalDateTime now, LocalDateTime target) {
    return target != null
        && target.getYear() == now.getYear()
        && target.getMonthValue() == now.getMonthValue()
        && target.getDayOfMonth() == now.getDayOfMonth()
        && target.getHour() == now.getHour()
        && target.getMinute() == now.getMinute();
  }

  /**
   * 判断是否已在本次触发时间之后触发过（去重）。
   */
  private boolean alreadyFiredThisRound(Reminder reminder, LocalDateTime target) {
    return reminder.getLastFiredAt() != null
        && !reminder.getLastFiredAt().isBefore(target);
  }
}
