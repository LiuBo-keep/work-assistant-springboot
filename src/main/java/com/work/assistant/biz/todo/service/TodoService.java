package com.work.assistant.biz.todo.service;

import com.work.assistant.biz.todo.metadata.TodoResponse;
import com.work.assistant.biz.todo.metadata.TodoSaveRequest;
import com.work.assistant.biz.todo.model.Todo;
import com.work.assistant.biz.todo.repository.TodoRepository;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * 待办事项服务。
 *
 * @author work-assistant
 */
@Service
public class TodoService {

  private static final DateTimeFormatter DATE_TIME_FORMATTER =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

  private final TodoRepository repository;

  public TodoService(TodoRepository repository) {
    this.repository = repository;
  }

  /**
   * 查询当前用户全部待办（按创建时间倒序）。
   */
  public List<TodoResponse> list(String owner) {
    return repository.findByOwnerOrderByCreatedAtDesc(owner).stream()
        .map(this::toResponse)
        .toList();
  }

  /**
   * 新增或修改待办。
   */
  @Transactional(rollbackOn = Exception.class)
  public TodoResponse save(TodoSaveRequest request, String owner) {
    if (isBlank(request.getTitle())) {
      throw new IllegalArgumentException("标题不能为空");
    }

    Todo todo;
    boolean creating = isBlank(request.getId());
    if (creating) {
      todo = new Todo();
      todo.setOwner(owner);
      todo.setCreatedAt(LocalDateTime.now());
    } else {
      todo = repository.findById(request.getId())
          .filter(t -> owner.equals(t.getOwner()))
          .orElseThrow(() -> new IllegalArgumentException("待办不存在或无权访问"));
    }

    todo.setTitle(request.getTitle().trim());
    todo.setDesc(request.getDesc());
    todo.setPriority(isBlank(request.getPriority()) ? "medium" : request.getPriority().trim());
    todo.setDueDate(blankToNull(request.getDueDate()));
    todo.setTags(joinTags(request.getTags()));

    // 完成状态切换：由未完成 -> 完成时记录完成时间
    boolean wasDone = Boolean.TRUE.equals(todo.getDone());
    boolean nowDone = Boolean.TRUE.equals(request.getDone());
    todo.setDone(nowDone);
    if (nowDone && !wasDone) {
      todo.setDoneAt(LocalDateTime.now());
    } else if (!nowDone) {
      todo.setDoneAt(null);
    }

    todo.setUpdatedAt(LocalDateTime.now());

    return toResponse(repository.save(todo));
  }

  /**
   * 切换完成状态。
   */
  @Transactional(rollbackOn = Exception.class)
  public TodoResponse toggle(String id, String owner) {
    Todo todo = repository.findById(id)
        .filter(t -> owner.equals(t.getOwner()))
        .orElseThrow(() -> new IllegalArgumentException("待办不存在或无权访问"));
    todo.setDone(!Boolean.TRUE.equals(todo.getDone()));
    todo.setDoneAt(Boolean.TRUE.equals(todo.getDone()) ? LocalDateTime.now() : null);
    todo.setUpdatedAt(LocalDateTime.now());
    return toResponse(repository.save(todo));
  }

  /**
   * 删除待办。
   */
  @Transactional(rollbackOn = Exception.class)
  public void delete(String id, String owner) {
    if (isBlank(id)) {
      return;
    }
    repository.findById(id)
        .filter(t -> owner.equals(t.getOwner()))
        .ifPresent(repository::delete);
  }

  /**
   * 清除当前用户所有已完成待办。
   */
  @Transactional(rollbackOn = Exception.class)
  public void clearDone(String owner) {
    repository.findByOwnerOrderByCreatedAtDesc(owner).stream()
        .filter(t -> Boolean.TRUE.equals(t.getDone()))
        .forEach(repository::delete);
  }

  private TodoResponse toResponse(Todo todo) {
    TodoResponse response = new TodoResponse();
    response.setId(todo.getId());
    response.setTitle(todo.getTitle());
    response.setDesc(todo.getDesc());
    response.setPriority(todo.getPriority());
    response.setDueDate(todo.getDueDate());
    response.setTags(splitTags(todo.getTags()));
    response.setDone(todo.getDone());
    if (todo.getDoneAt() != null) {
      response.setDoneAt(todo.getDoneAt().format(DATE_TIME_FORMATTER));
    }
    if (todo.getCreatedAt() != null) {
      response.setCreatedAt(todo.getCreatedAt().format(DATE_TIME_FORMATTER));
    }
    if (todo.getUpdatedAt() != null) {
      response.setUpdatedAt(todo.getUpdatedAt().format(DATE_TIME_FORMATTER));
    }
    return response;
  }

  private String joinTags(List<String> tags) {
    if (tags == null || tags.isEmpty()) {
      return null;
    }
    return String.join(",", tags.stream().filter(t -> t != null && !t.trim().isEmpty()).map(String::trim).toList());
  }

  private List<String> splitTags(String raw) {
    if (raw == null || raw.trim().isEmpty()) {
      return new ArrayList<>();
    }
    List<String> result = new ArrayList<>();
    for (String part : raw.split(",")) {
      if (!part.trim().isEmpty()) {
        result.add(part.trim());
      }
    }
    return result;
  }

  private String blankToNull(String value) {
    return isBlank(value) ? null : value.trim();
  }

  private boolean isBlank(String value) {
    return value == null || value.trim().isEmpty();
  }
}
