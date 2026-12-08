package com.work.assistant.config.ratelimit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口级限流注解。
 *
 * <p>标注在 Controller 方法上，用于对单个接口做差异化限流。默认按「用户（owner）」
 * 维度限流，从根本上规避多账户经同一出口（NAT/网关）共享 IP 时被误伤的问题——
 * 每个账户独立计数，互不影响。
 *
 * <p>仅对经由 HTTP 请求进入的 Controller 方法生效（由 {@link UserRateLimitInterceptor}
 * 解析）。定时任务（scheduled）等内部调用不经过拦截器，天然不参与限流。
 *
 * @author aidan.liu
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

  /**
   * 窗口内允许的最大请求次数。
   */
  int limit() default 30;

  /**
   * 限流窗口时长，单位秒。
   */
  int window() default 1;

  /**
   * 限流维度。
   *
   * <p>{@link Dimension#USER}：按当前登录用户（owner）计数，业务接口默认维度；
   * {@link Dimension#IP}：按客户端 IP 计数，用于登录等无法拿到 owner 的场景；
   * {@link Dimension#GLOBAL}：全局共享一个计数器，用于保护重资源接口的总量。
   */
  Dimension dimension() default Dimension.USER;

  /**
   * 超限时返回给用户的提示信息。
   */
  String message() default "请求过于频繁，请稍后再试";

  /**
   * 限流维度枚举。
   */
  enum Dimension {
    /**
     * 按用户（owner）维度限流，默认。
     */
    USER,

    /**
     * 按客户端 IP 维度限流。
     */
    IP,

    /**
     * 全局维度限流，所有请求共享一个计数器。
     */
    GLOBAL
  }
}
