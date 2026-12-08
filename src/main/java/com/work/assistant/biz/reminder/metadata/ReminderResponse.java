package com.work.assistant.biz.reminder.metadata;

import java.util.List;
import lombok.Data;

/**
 * 定时提醒响应。
 *
 * @author work-assistant
 */
@Data
public class ReminderResponse {

  /**
   * 主键。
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
   * 分类。
   */
  private String category;

  /**
   * 重复方式：once/daily/weekly。
   */
  private String repeatType;

  /**
   * 每周重复的星期（整数 0-6）。
   */
  private List<Integer> weekdays;

  /**
   * 每天/每周的触发时刻（HH:mm）。
   */
  private String triggerTime;

  /**
   * 通知渠道。
   */
  private String notifyChannel;

  /**
   * 是否启用。
   */
  private Boolean enabled;

  /**
   * 下一次触发时间（服务端计算，用于前端展示倒计时；ISO-8601 字符串）。
   */
  private String nextFireAt;

  /**
   * 更新时间（ISO-8601 字符串）。
   */
  private String updatedAt;
}
