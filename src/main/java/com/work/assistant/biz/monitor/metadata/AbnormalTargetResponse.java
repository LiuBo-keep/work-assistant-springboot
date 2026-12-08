package com.work.assistant.biz.monitor.metadata;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 异常目标（自动检测到的频繁触发限流的账户/IP）响应。
 *
 * @author work-assistant
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AbnormalTargetResponse {

  /**
   * 目标类型：USER（账户）/ IP（IP 地址）。
   */
  private String targetType;

  /**
   * 目标值：账户名或 IP 地址。
   */
  private String targetValue;

  /**
   * 累计触发限流的次数（自服务启动或上次清除统计以来）。
   */
  private long violationCount;

  /**
   * 最后违规时间（epoch 毫秒）。
   */
  private long lastViolationTime;

  /**
   * 最后触发限流的接口路径。
   */
  private String lastPath;

  /**
   * 是否已被拉黑（用于前端展示「已拉黑」状态，避免重复拉黑）。
   */
  private boolean blocked;
}
