package com.work.assistant.biz.monitor.metadata;

import lombok.Data;

/**
 * 限流黑名单保存请求。
 *
 * @author work-assistant
 */
@Data
public class RateLimitBlockSaveRequest {

  /**
   * 主键（新增时为空）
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
   * 拉黑原因（可选）
   */
  private String reason;

  /**
   * 是否生效（解除拉黑时置为 false）
   */
  private Boolean enabled;
}
