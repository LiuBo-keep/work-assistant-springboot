package com.work.assistant.biz.reminder.controller;

import com.work.assistant.biz.reminder.metadata.ReminderResponse;
import com.work.assistant.biz.reminder.metadata.ReminderSaveRequest;
import com.work.assistant.biz.reminder.model.Reminder;
import com.work.assistant.biz.reminder.service.ReminderService;
import com.work.assistant.biz.reminder.service.ReminderSseRegistry;
import com.work.assistant.common.security.TokenUtils;
import com.work.assistant.common.security.TokenUtils.TokenInfo;
import com.work.assistant.config.ratelimit.RateLimit;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 定时提醒控制器。
 *
 * @author work-assistant
 */
@RestController
@RequestMapping("/api/v1/reminder")
public class ReminderController {

  private final ReminderService reminderService;
  private final ReminderSseRegistry sseRegistry;

  public ReminderController(ReminderService reminderService, ReminderSseRegistry sseRegistry) {
    this.reminderService = reminderService;
    this.sseRegistry = sseRegistry;
  }

  /**
   * 查询当前用户的全部提醒。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @GetMapping("/list")
  public List<ReminderResponse> list(@RequestAttribute("authUserName") String owner) {
    return reminderService.list(owner);
  }

  /**
   * 新增或修改提醒。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @PostMapping("/save")
  public ReminderResponse save(@RequestAttribute("authUserName") String owner,
                               @RequestBody ReminderSaveRequest request) {
    return reminderService.save(request, owner);
  }

  /**
   * 删除提醒。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @DeleteMapping("/{id}")
  public void delete(@RequestAttribute("authUserName") String owner,
                     @PathVariable("id") String id) {
    reminderService.delete(id, owner);
  }

  /**
   * 切换启用状态。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @PostMapping("/{id}/toggle")
  public ReminderResponse toggle(@RequestAttribute("authUserName") String owner,
                                 @PathVariable("id") String id) {
    return reminderService.toggle(id, owner);
  }

  /**
   * 测试提醒（立即通过 SSE 推送一条测试消息到当前用户）。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @PostMapping("/{id}/test")
  public Map<String, Object> test(@RequestAttribute("authUserName") String owner,
                                  @PathVariable("id") String id) {
    // 测试推送：直接向当前用户推送一条该提醒的实时消息。
    Reminder reminder = reminderService.findByIdForOwner(id, owner);
    if (reminder == null) {
      return Map.of("success", false, "message", "提醒不存在");
    }
    sseRegistry.send(owner, buildSsePayload(reminder));
    return Map.of("success", true);
  }

  /**
   * SSE 实时推送端点。
   *
   * <p>EventSource 无法自定义请求头，token 通过 query 参数传递，
   * 由 {@code AuthInterceptor} 兜底解析。鉴权通过后，用户名写入请求属性。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public SseEmitter stream(@RequestAttribute(value = "authUserName", required = false) String owner,
                           @RequestParam(value = "token", required = false) String token) {
    // 若拦截器未解析出用户名（理论上不会，AuthInterceptor 会先校验 token），
    // 此处兜底再解析一次，保证 SSE 长连接鉴权可靠。
    String resolvedUser = owner;
    if (resolvedUser == null && token != null) {
      TokenInfo info = TokenUtils.verify(token);
      resolvedUser = info == null ? null : info.getUserName();
    }
    if (resolvedUser == null) {
      throw new IllegalArgumentException("未授权的连接");
    }
    return sseRegistry.register(resolvedUser);
  }

  /**
   * 构造 SSE 推送的 payload（JSON 字符串）。
   */
  public static String buildSsePayload(Reminder reminder) {
    String description = reminder.getDescription() == null ? "" : reminder.getDescription();
    return "{\"id\":\"" + escape(reminder.getId()) + "\","
        + "\"title\":\"" + escape(reminder.getTitle()) + "\","
        + "\"description\":\"" + escape(description) + "\","
        + "\"category\":\"" + escape(reminder.getCategory()) + "\"}";
  }

  private static String escape(String value) {
    if (value == null) {
      return "";
    }
    return value.replace("\\", "\\\\").replace("\"", "\\\"");
  }
}
