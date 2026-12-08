package com.work.assistant.config.ratelimit;

import com.work.assistant.biz.monitor.service.RateLimitBlockService;
import com.work.assistant.config.security.AuthInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 用户级限流拦截器。
 *
 * <p>在鉴权（{@link AuthInterceptor}）之后执行，以「用户（owner）」为主维度对
 * 标注了 {@link RateLimit} 注解的接口做精细化限流。每个账户独立计数，从根本上
 * 规避多账户经同一出口（NAT/网关）共享 IP 时被误伤的问题。
 *
 * <p>执行顺序由 {@code WebMvcConfig} 保证：本拦截器注册在 {@code authInterceptor}
 * 之后，因此可安全读取 {@code authUserName} 请求属性。未标注注解的接口不受本
 * 拦截器影响，仍由全局 IP 兜底限流保护。定时任务（scheduled）不经过 HTTP 拦截器，
 * 天然不参与限流。
 *
 * @author aidan.liu
 */
@Component
@RequiredArgsConstructor
public class UserRateLimitInterceptor implements HandlerInterceptor {

  private final SlidingWindowRateLimiter slidingWindowRateLimiter;
  private final RateLimitBlockService rateLimitBlockService;

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
      throws Exception {

    // 黑名单校验：命中拉黑账户直接拒绝（优先级最高，先于注解限流）。
    Object ownerAttr = request.getAttribute(AuthInterceptor.ATTR_USER_NAME);
    if (ownerAttr != null && rateLimitBlockService.isUserBlocked(ownerAttr.toString())) {
      writeBlocked(response);
      return false;
    }

    // 仅处理 Controller 方法，静态资源 / 非方法处理器直接放行。
    if (!(handler instanceof HandlerMethod handlerMethod)) {
      return true;
    }

    RateLimit rateLimit = handlerMethod.getMethodAnnotation(RateLimit.class);
    if (rateLimit == null) {
      return true;
    }

    String key = resolveKey(request, handlerMethod, rateLimit);
    if (key == null) {
      // 维度为 USER 但当前请求无 owner（理论不应发生，因为鉴权在前），安全起见放行。
      return true;
    }

    long windowMillis = rateLimit.window() * 1000L;
    if (slidingWindowRateLimiter.tryAcquire(key, rateLimit.limit(), windowMillis)) {
      return true;
    }

    writeTooManyRequests(response, rateLimit);
    return false;
  }

  /**
   * 依据注解维度生成限流 key。
   */
  private String resolveKey(HttpServletRequest request, HandlerMethod handlerMethod, RateLimit rateLimit) {
    String path = request.getRequestURI();
    switch (rateLimit.dimension()) {
      case IP -> {
        return "ratelimit:ip:" + getClientIp(request);
      }
      case GLOBAL -> {
        return "ratelimit:global:" + path;
      }
      case USER -> {
        Object owner = request.getAttribute(AuthInterceptor.ATTR_USER_NAME);
        if (owner == null) {
          return null;
        }
        return "ratelimit:user:" + owner + ":" + path;
      }
      default -> {
        return null;
      }
    }
  }

  private void writeTooManyRequests(HttpServletResponse response, RateLimit rateLimit) throws Exception {
    response.setStatus(429);
    response.setHeader("Retry-After", String.valueOf(rateLimit.window()));
    response.setContentType("application/json;charset=UTF-8");
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    response.getWriter().write(
        "{\"code\":429,\"message\":\"" + rateLimit.message() + "\",\"data\":null}");
  }

  private void writeBlocked(HttpServletResponse response) throws Exception {
    response.setStatus(403);
    response.setContentType("application/json;charset=UTF-8");
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    response.getWriter().write(
        "{\"code\":403,\"message\":\"该账户已被限制访问\",\"data\":null}");
  }

  private String getClientIp(HttpServletRequest request) {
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
