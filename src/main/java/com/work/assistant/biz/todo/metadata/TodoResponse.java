package com.work.assistant.biz.todo.metadata;

import java.util.List;
import lombok.Data;

/**
 * 待办事项响应。
 *
 * @author work-assistant
 */
@Data
public class TodoResponse {

  /**
   * 主键
   */
  private String id;

  /**
   * 标题
   */
  private String title;

  /**
   * 描述
   */
  private String desc;

  /**
   * 优先级
   */
  private String priority;

  /**
   * 截止日期
   */
  private String dueDate;

  /**
   * 标签列表
   */
  private List<String> tags;

  /**
   * 是否完成
   */
  private Boolean done;

  /**
   * 完成时间（ISO-8601）
   */
  private String doneAt;

  /**
   * 创建时间（ISO-8601）
   */
  private String createdAt;

  /**
   * 更新时间（ISO-8601）
   */
  private String updatedAt;
}
