package com.work.assistant.biz.reminder.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 定时提醒。
 *
 * <p>字段含义：
 * <ul>
 *   <li>{@code repeatType}：重复方式，{@code once}（仅一次）/ {@code daily}（每天）/ {@code weekly}（每周）；</li>
 *   <li>{@code weekdays}：每周重复时生效的星期（0-6，逗号分隔，0=周日），仅 weekly 使用；</li>
 *   <li>{@code triggerTime}：每天/每周的触发时刻（HH:mm）；</li>
 *   <li>{@code remindAt}：仅一次的触发时间（精确到分钟）；</li>
 *   <li>{@code nextFireAt}：由服务端计算并返回的下一次触发时间，用于前端展示倒计时；</li>
 *   <li>{@code owner}：所属用户，取自鉴权令牌用户名，用于多用户数据隔离。</li>
 * </ul>
 *
 * @author work-assistant
 */
@ToString
@Getter
@Setter
@Entity
@Table(name = "reminder")
public class Reminder {

  /**
   * 主键。
   */
  @Id
  @GeneratedValue(generator = "system-uuid")
  @Column(name = "id")
  private String id;

  /**
   * 所属用户（数据隔离）。
   */
  @Column(name = "owner", nullable = false)
  private String owner;

  /**
   * 提醒标题。
   */
  @Column(name = "title", nullable = false)
  private String title;

  /**
   * 提醒内容（备注）。
   */
  @Column(name = "description")
  private String description;

  /**
   * 分类：work/water/meeting/rest/other。
   */
  @Column(name = "category")
  private String category;

  /**
   * 重复方式：once/daily/weekly。
   */
  @Column(name = "repeat_type", nullable = false)
  private String repeatType;

  /**
   * 每周重复的星期（0-6，逗号分隔，0=周日）。
   */
  @Column(name = "weekdays")
  private String weekdays;

  /**
   * 每天/每周的触发时刻（HH:mm）。
   */
  @Column(name = "trigger_time")
  private String triggerTime;

  /**
   * 仅一次的触发时间。
   */
  @Column(name = "remind_at")
  private LocalDateTime remindAt;

  /**
   * 通知渠道：WEB（网页弹窗）/ DING_TALK / PUSH_PLUS。
   */
  @Column(name = "notify_channel", nullable = false)
  private String notifyChannel;

  /**
   * 是否启用。
   */
  @Column(name = "enabled", nullable = false)
  private Boolean enabled = true;

  /**
   * 上次触发时间（用于 once 触发后停用、daily/weekly 去重）。
   */
  @Column(name = "last_fired_at")
  private LocalDateTime lastFiredAt;

  /**
   * 创建时间。
   */
  @Column(name = "created_at")
  private LocalDateTime createdAt;

  /**
   * 更新时间。
   */
  @Column(name = "updated_at")
  private LocalDateTime updatedAt;
}
