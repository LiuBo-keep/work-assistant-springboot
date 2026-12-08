package com.work.assistant.config.ratelimit;

/**
 * @author aidan.liu
 * @version 1.0
 * @since 2026/6/3 11:25
 */
public final class RateLimitConstants {

  /**
   * 全局 IP 兜底限流：每秒允许请求次数。
   *
   * <p>仅用于拦截匿名洪水 / DDoS，阈值放宽到共享出口（NAT/网关）正常业务
   * 也不易触发的量级。真正的精细化限流由 {@code UserRateLimitInterceptor}
   * 按用户（owner）维度执行，避免多账户共用出口 IP 被误伤。
   */
  public static final int MAX_REQUEST_PER_SECOND = 300;

  /**
   * 登录接口专用严格 IP 限流：窗口内允许次数。
   *
   * <p>登录前无法获取 owner，IP 是唯一可用维度，用于防密码爆破。
   */
  public static final int LOGIN_LIMIT = 5;

  /**
   * 登录接口专用限流窗口时长（秒）。
   */
  public static final int LOGIN_WINDOW_SECONDS = 60;

  /**
   * 最大IP缓存数
   */
  public static final int MAX_IP_CACHE_SIZE = 100_000;

  /**
   * 5分钟无访问自动清理
   */
  public static final long EXPIRE_MILLIS = 5 * 60 * 1000L;

  private RateLimitConstants() {
  }
}
