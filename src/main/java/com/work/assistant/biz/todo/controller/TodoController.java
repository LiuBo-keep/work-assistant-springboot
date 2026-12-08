package com.work.assistant.biz.todo.controller;

import com.work.assistant.biz.todo.metadata.TodoResponse;
import com.work.assistant.biz.todo.metadata.TodoSaveRequest;
import com.work.assistant.biz.todo.service.TodoService;
import com.work.assistant.config.ratelimit.RateLimit;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 待办事项控制器。
 *
 * @author work-assistant
 */
@RestController
@RequestMapping("/api/v1/todo")
public class TodoController {

  private final TodoService todoService;

  public TodoController(TodoService todoService) {
    this.todoService = todoService;
  }

  /**
   * 查询当前用户全部待办。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @GetMapping("/list")
  public List<TodoResponse> list(@RequestAttribute("authUserName") String owner) {
    return todoService.list(owner);
  }

  /**
   * 新增或修改待办。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @PostMapping("/save")
  public TodoResponse save(@RequestAttribute("authUserName") String owner,
                           @RequestBody TodoSaveRequest request) {
    return todoService.save(request, owner);
  }

  /**
   * 切换完成状态。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @PostMapping("/{id}/toggle")
  public TodoResponse toggle(@RequestAttribute("authUserName") String owner,
                             @PathVariable("id") String id) {
    return todoService.toggle(id, owner);
  }

  /**
   * 删除待办。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @DeleteMapping("/{id}")
  public void delete(@RequestAttribute("authUserName") String owner,
                     @PathVariable("id") String id) {
    todoService.delete(id, owner);
  }

  /**
   * 清除已完成待办。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @DeleteMapping("/done")
  public void clearDone(@RequestAttribute("authUserName") String owner) {
    todoService.clearDone(owner);
  }
}
