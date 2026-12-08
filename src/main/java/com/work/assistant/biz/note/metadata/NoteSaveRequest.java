package com.work.assistant.biz.note.metadata;

import lombok.Data;

/**
 * 工作笔记保存请求。
 *
 * @author work-assistant
 */
@Data
public class NoteSaveRequest {

  /**
   * 主键（新增时为空）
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
}
