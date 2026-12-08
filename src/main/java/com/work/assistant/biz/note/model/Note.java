package com.work.assistant.biz.note.model;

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
 * 工作笔记。
 *
 * @author work-assistant
 */
@ToString
@Getter
@Setter
@Entity
@Table(name = "note")
public class Note {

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
   * 笔记标题
   */
  @Column(name = "title", nullable = false)
  private String title;

  /**
   * 笔记内容（Markdown）
   */
  @Column(name = "content")
  private String content;

  /**
   * 分类
   */
  @Column(name = "category")
  private String category;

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
