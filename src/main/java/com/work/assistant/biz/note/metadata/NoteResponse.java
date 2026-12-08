package com.work.assistant.biz.note.metadata;

import lombok.Data;

/**
 * 工作笔记响应。
 *
 * @author work-assistant
 */
@Data
public class NoteResponse {

  /**
   * 主键
   */
  private String id;

  /**
   * 标题
   */
  private String title;

  /**
   * 内容（Markdown）
   */
  private String content;

  /**
   * 分类
   */
  private String category;

  /**
   * 创建时间（ISO-8601）
   */
  private String createdAt;

  /**
   * 更新时间（ISO-8601）
   */
  private String updatedAt;
}
