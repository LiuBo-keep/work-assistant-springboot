package com.work.assistant.biz.reminder.service;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 提醒 SSE 客户端注册中心。
 *
 * <p>维护「用户名 → 该用户所有在线 SseEmitter」的映射，用于定时任务触发提醒时
 * 向对应在线用户推送实时消息。采用 {@link ConcurrentHashMap} + {@link CopyOnWriteArraySet}
 * 保证并发安全。
 *
 * @author work-assistant
 */
@Slf4j
@Component
public class ReminderSseRegistry {

  private final Map<String, Set<SseEmitter>> emittersByUser = new ConcurrentHashMap<>();

  /**
   * 注册一个客户端连接。
   *
   * @param owner 用户名
   * @return 新创建的 SseEmitter
   */
  public SseEmitter register(String owner) {
    SseEmitter emitter = new SseEmitter(0L);
    Set<SseEmitter> set = emittersByUser.computeIfAbsent(owner, k -> new CopyOnWriteArraySet<>());
    set.add(emitter);

    emitter.onCompletion(() -> remove(owner, emitter));
    emitter.onTimeout(() -> remove(owner, emitter));
    emitter.onError(e -> remove(owner, emitter));
    return emitter;
  }

  /**
   * 向指定用户的所有在线连接推送消息。
   *
   * @param owner 用户名
   * @param data     消息体（JSON 字符串）
   */
  public void send(String owner, String data) {
    Set<SseEmitter> set = emittersByUser.get(owner);
    if (set == null || set.isEmpty()) {
      return;
    }
    for (SseEmitter emitter : set) {
      try {
        emitter.send(SseEmitter.event()
            .name("reminder")
            .data(data));
      } catch (IOException | IllegalStateException e) {
        log.debug("send reminder sse to [{}] failed: {}", owner, e.getMessage());
        remove(owner, emitter);
      }
    }
  }

  private void remove(String owner, SseEmitter emitter) {
    Set<SseEmitter> set = emittersByUser.get(owner);
    if (set != null) {
      set.remove(emitter);
      if (set.isEmpty()) {
        emittersByUser.remove(owner);
      }
    }
  }
}
