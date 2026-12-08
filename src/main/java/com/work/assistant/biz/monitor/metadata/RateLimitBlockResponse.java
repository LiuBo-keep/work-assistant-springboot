package com.work.assistant.biz.monitor.metadata;

import lombok.Data;

/**
 * 限流黑名单响应。
 *
 * @author work-assistant
 */
@Data
public class RateLimitBlockResponse {

  /**
   * 主键
   */
  private String id;

  /**
   * 目标类型：USER / IP
   */
  private String targetType;

  /**
   * 目标值：账户名或 IP 地址
   */
  private String targetValue;

  /**
   * 拉黑原因
   */
  private String reason;

  /**
   * 是否生效
   */
  private Boolean enabled;

  /**
   * 操作人
   */
  private String operator;

  /**
   * 创建时间（ISO-8601）
   */
  private String createdAt;

  /**
   * 更新时间（ISO-8601）
   */
  private String updatedAt;
}
