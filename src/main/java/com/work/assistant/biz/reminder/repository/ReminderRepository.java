package com.work.assistant.biz.reminder.repository;

import com.work.assistant.biz.reminder.model.Reminder;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * 定时提醒仓储。
 *
 * @author work-assistant
 */
@Repository
public interface ReminderRepository extends JpaRepository<Reminder, String> {

  /**
   * 查询指定用户的全部提醒（按创建时间倒序）。
   */
  List<Reminder> findByOwnerOrderByCreatedAtDesc(String owner);

  /**
   * 查询启用中、且已到触发时间的「仅一次」提醒（用于定时扫描）。
   *
   * <p>扫描条件：{@code enabled = true} 且 {@code repeat_type = 'once'} 且
   * {@code remind_at <= now} 且 {@code remind_at > last_fired_at}（避免重复触发）。
   */
  @Query("""
      select r from Reminder r
      where r.enabled = true
        and r.repeatType = 'once'
        and r.remindAt <= :now
        and (r.lastFiredAt is null or r.remindAt > r.lastFiredAt)
      """)
  List<Reminder> findDueOnceReminders(@Param("now") LocalDateTime now);

  /**
   * 查询启用中的周期性提醒（daily/weekly），用于定时扫描。
   */
  @Query("""
      select r from Reminder r
      where r.enabled = true
        and r.repeatType in ('daily', 'weekly')
      """)
  List<Reminder> findEnabledRecurringReminders();
}
