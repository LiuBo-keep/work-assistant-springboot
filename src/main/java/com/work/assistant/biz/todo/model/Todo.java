package com.work.assistant.biz.todo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 待办事项。
 *
 * @author work-assistant
 */
@ToString
@Getter
@Setter
@Entity
@Table(name = "todo")
public class Todo {

  /**
   * 主键
   */
  @Id
  @GeneratedValue(generator = "system-uuid")
  @Column(name = "id")
  private String id;

  /**
   * 所属用户（数据隔离）
   */
  @Column(name = "owner", nullable = false)
  private String owner;

  /**
   * 任务标题
   */
  @Column(name = "title", nullable = false)
  private String title;

  /**
   * 描述
   */
  @Column(name = "desc")
  private String desc;

  /**
   * 优先级：high/medium/low
   */
  @Column(name = "priority")
  private String priority;

  /**
   * 截止日期（yyyy-MM-dd）
   */
  @Column(name = "due_date")
  private String dueDate;

  /**
   * 标签（逗号分隔）
   */
  @Column(name = "tags")
  private String tags;

  /**
   * 是否完成
   */
  @Column(name = "done")
  private Boolean done = Boolean.FALSE;

  /**
   * 完成时间
   */
  @Column(name = "done_at")
  private LocalDateTime doneAt;

  /**
   * 创建时间
   */
  @Column(name = "created_at")
  private LocalDateTime createdAt;

  /**
   * 更新时间
   */
  @Column(name = "updated_at")
  private LocalDateTime updatedAt;

  @Version
  @Column(name = "version_num")
  private Integer versionNum = 0;
}
