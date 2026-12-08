package com.work.assistant.biz.monitor.controller;

import com.work.assistant.biz.monitor.metadata.RateLimitBlockSaveRequest;
import com.work.assistant.biz.monitor.service.RateLimitBlockService;
import com.work.assistant.common.response.RestResponse;
import com.work.assistant.config.ratelimit.RateLimit;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 限流黑名单控制器（仅管理员）。
 *
 * <p>提供账户/IP 的拉黑与解除拉黑管理接口，供「系统监控 - 异常账户/IP」页面调用。
 * 权限由路由与拦截器保证（仅 ADMIN 角色可访问）。
 *
 * @author work-assistant
 */
@RestController
@RequestMapping("/api/v1/monitor/blocklist")
public class RateLimitBlockController {

  private final RateLimitBlockService rateLimitBlockService;

  public RateLimitBlockController(RateLimitBlockService rateLimitBlockService) {
    this.rateLimitBlockService = rateLimitBlockService;
  }

  /**
   * 查询全部黑名单条目。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @GetMapping("/list")
  public RestResponse list() {
    return RestResponse.success(rateLimitBlockService.list());
  }

  /**
   * 自动检测异常目标（频繁触发限流的账户/IP）。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @GetMapping("/abnormal")
  public RestResponse abnormal() {
    return RestResponse.success(rateLimitBlockService.listAbnormal());
  }

  /**
   * 清除异常检测统计（重置违规计数）。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @DeleteMapping("/abnormal/clear")
  public RestResponse clearAbnormal() {
    rateLimitBlockService.clearAbnormalStats();
    return RestResponse.success();
  }

  /**
   * 拉黑或解除拉黑（enabled=false 即解除）。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @PostMapping("/save")
  public RestResponse save(@RequestAttribute("authUserName") String operator,
                           @RequestBody RateLimitBlockSaveRequest request) {
    return RestResponse.success(rateLimitBlockService.save(request, operator));
  }

  /**
   * 删除黑名单条目（物理删除，等价解除拉黑）。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @DeleteMapping("/{id}")
  public RestResponse delete(@PathVariable("id") String id) {
    rateLimitBlockService.delete(id);
    return RestResponse.success();
  }
}
