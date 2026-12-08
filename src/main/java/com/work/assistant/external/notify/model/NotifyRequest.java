package com.work.assistant.external.notify.model;

import com.work.assistant.external.notify.enums.NotifyType;
import java.util.List;
import java.util.Map;
import lombok.Data;

/**
 * 通知请求。
 *
 * @author work-assistant
 */
@Data
public class NotifyRequest {

  /**
   * 通知类型
   */
  private NotifyType notifyType;

  /**
   * 所属用户（用于按用户取通知渠道配置，实现多用户隔离）
   */
  private String owner;


  /**
   * 通知标题
   */
  private String title;

  /**
   * 通知内容
   */
  private String content;

  /**
   * 接收人
   */
  private List<String> receivers;

  /**
   * 扩展参数
   */
  private Map<String, Object> ext;
}
