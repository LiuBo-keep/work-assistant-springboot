package com.work.assistant.config.ratelimit;

import com.work.assistant.biz.monitor.service.RateLimitBlockService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 全局 IP 兜底限流拦截器（最外层，先于鉴权执行）。
 *
 * <p>职责：拦截匿名洪水 / DDoS。全局阈值已放宽（见
 * {@link RateLimitConstants#MAX_REQUEST_PER_SECOND}），避免多账户共用出口 IP 被误伤。
 *
 * <p>登录接口（{@code /api/v1/token}）在鉴权前无法获取 owner，是唯一合理的
 * IP 严格限流点，单独使用严格阈值（{@link RateLimitConstants#LOGIN_LIMIT} /
 * {@link RateLimitConstants#LOGIN_WINDOW_SECONDS}）防密码爆破。
 *
 * <p>业务接口的精细化限流由 {@link UserRateLimitInterceptor} 按用户维度执行。
 *
 * @author aidan.liu
 * @version 1.0
 * @since 2026/6/3 11:27
 */
@Component
@RequiredArgsConstructor
public class RateLimitInterceptor
    implements HandlerInterceptor {

  private static final String LOGIN_PATH = "/api/v1/token";

  private final IpRateLimiter ipRateLimiter;
  private final SlidingWindowRateLimiter slidingWindowRateLimiter;
  private final RateLimitBlockService rateLimitBlockService;

  @Override
  public boolean preHandle(
      HttpServletRequest request,
      HttpServletResponse response,
      Object handler) throws Exception {

    String ip = getClientIp(request);

    // IP 黑名单校验：命中拉黑 IP 直接拒绝。
    if (rateLimitBlockService.isIpBlocked(ip)) {
      response.setStatus(403);
      response.setContentType("application/json;charset=UTF-8");
      response.getWriter().write("""
          {
            "code":403,
            "message":"该IP已被限制访问"
          }
          """);
      return false;
    }

    // 登录接口：严格 IP 限流，防爆破。
    if (LOGIN_PATH.equals(request.getRequestURI())) {
      String key = "ratelimit:login:" + ip;
      if (!slidingWindowRateLimiter.tryAcquire(
          key,
          RateLimitConstants.LOGIN_LIMIT,
          RateLimitConstants.LOGIN_WINDOW_SECONDS * 1000L)) {
        writeTooManyRequests(response);
        return false;
      }
      return true;
    }

    // 其余接口：放宽的 IP 兜底限流。
    if (!ipRateLimiter.allow(ip)) {
      writeTooManyRequests(response);
      return false;
    }

    return true;
  }

  private void writeTooManyRequests(
      HttpServletResponse response) throws Exception {
    response.setStatus(429);
    response.setContentType(
        "application/json;charset=UTF-8");
    response.getWriter().write("""
        {
          "code":429,
          "message":"Too Many Requests"
        }
        """);
  }

  private String getClientIp(
      HttpServletRequest request) {

    String ip = request.getHeader("X-Forwarded-For");

    if (ip != null && !ip.isBlank()) {
      int idx = ip.indexOf(",");
      return idx > 0 ? ip.substring(0, idx).trim() : ip.trim();
    }

    ip = request.getHeader("X-Real-IP");
    if (ip != null && !ip.isBlank()) {
      return ip;
    }
    return request.getRemoteAddr();
  }
}
