package com.work.assistant.biz.note.controller;

import com.work.assistant.biz.note.metadata.NoteResponse;
import com.work.assistant.biz.note.metadata.NoteSaveRequest;
import com.work.assistant.biz.note.service.NoteService;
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
 * 工作笔记控制器。
 *
 * @author work-assistant
 */
@RestController
@RequestMapping("/api/v1/note")
public class NoteController {

  private final NoteService noteService;

  public NoteController(NoteService noteService) {
    this.noteService = noteService;
  }

  /**
   * 查询当前用户全部笔记。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @GetMapping("/list")
  public List<NoteResponse> list(@RequestAttribute("authUserName") String owner) {
    return noteService.list(owner);
  }

  /**
   * 新增或修改笔记。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @PostMapping("/save")
  public NoteResponse save(@RequestAttribute("authUserName") String owner,
                           @RequestBody NoteSaveRequest request) {
    return noteService.save(request, owner);
  }

  /**
   * 删除笔记。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @DeleteMapping("/{id}")
  public void delete(@RequestAttribute("authUserName") String owner,
                     @PathVariable("id") String id) {
    noteService.delete(id, owner);
  }
}
