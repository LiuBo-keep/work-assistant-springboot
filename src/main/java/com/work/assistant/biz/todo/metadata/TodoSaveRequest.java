package com.work.assistant.biz.todo.metadata;

import lombok.Data;

/**
 * 待办事项保存请求。
 *
 * @author work-assistant
 */
@Data
public class TodoSaveRequest {

  /**
   * 主键（新增时为空）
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
   * 优先级：high/medium/low
   */
  private String priority;

  /**
   * 截止日期（yyyy-MM-dd）
   */
  private String dueDate;

  /**
   * 标签列表
   */
  private java.util.List<String> tags;

  /**
   * 是否完成
   */
  private Boolean done;
}
