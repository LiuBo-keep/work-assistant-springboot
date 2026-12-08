package com.work.assistant.biz.reminder.metadata;

import java.util.List;
import lombok.Data;

/**
 * 定时提醒保存请求。
 *
 * @author work-assistant
 */
@Data
public class ReminderSaveRequest {

  /**
   * 主键（新增时为空）。
   */
  private String id;

  /**
   * 提醒标题。
   */
  private String title;

  /**
   * 提醒内容（备注）。
   */
  private String description;

  /**
   * 分类：work/water/meeting/rest/other。
   */
  private String category;

  /**
   * 重复方式：once/daily/weekly。
   */
  private String repeatType;

  /**
   * 每周重复的星期（整数 0-6，0=周日）。
   */
  private List<Integer> weekdays;

  /**
   * 每天/每周的触发时刻（HH:mm）。
   */
  private String triggerTime;

  /**
   * 仅一次的触发时间（ISO-8601 字符串，如 2026-11-30T10:00:00）。
   */
  private String remindAt;

  /**
   * 通知渠道：WEB/DING_TALK/PUSH_PLUS。
   */
  private String notifyChannel;
}
