package com.work.assistant.biz.monitor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 限流黑名单条目。
 *
 * <p>支持按「账户（USER）」或「IP（IP）」两种维度拉黑，供限流拦截器实时判定。
 * 命中黑名单的请求会被直接拒绝（403），不进入正常限流计数。
 *
 * @author work-assistant
 */
@ToString
@Getter
@Setter
@Entity
@Table(name = "rate_limit_block")
public class RateLimitBlock {

  /**
   * 主键
   */
  @Id
  @GeneratedValue(generator = "system-uuid")
  @Column(name = "id")
  private String id;

  /**
   * 拉黑目标类型：USER（账户）/ IP（IP 地址）。
   */
  @Column(name = "target_type", nullable = false)
  private String targetType;

  /**
   * 拉黑目标值：账户名或 IP 地址。
   */
  @Column(name = "target_value", nullable = false)
  private String targetValue;

  /**
   * 拉黑原因（可选）。
   */
  @Column(name = "reason")
  private String reason;

  /**
   * 是否生效。
   */
  @Column(name = "enabled", nullable = false)
  private Boolean enabled = Boolean.TRUE;

  /**
   * 操作人（登录账户）。
   */
  @Column(name = "operator")
  private String operator;

  /**
   * 创建时间。
   */
  @Column(name = "created_at")
  private LocalDateTime createdAt;

  /**
   * 更新时间。
   */
  @Column(name = "updated_at")
  private LocalDateTime updatedAt;
}
