package com.work.assistant.config.ratelimit;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 滑动窗口限流缓存的定时清理器。
 *
 * <p>周期性清理长时间无访问的限流 key，防止内存无限增长。仅维护
 * {@link SlidingWindowRateLimiter} 的缓存，与 IP 兜底限流的
 * {@link IpCacheCleaner} 职责分离。
 *
 * @author aidan.liu
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SlidingWindowCacheCleaner {

  private final SlidingWindowRateLimiter slidingWindowRateLimiter;

  /**
   * 每分钟清理一次，过期阈值与 {@link RateLimitConstants#EXPIRE_MILLIS} 保持一致。
   */
  @Scheduled(fixedDelay = 60_000)
  public void clean() {
    slidingWindowRateLimiter.cleanExpired(RateLimitConstants.EXPIRE_MILLIS);
    log.debug("Sliding window key count: {}", slidingWindowRateLimiter.currentKeyCount());
  }
}
