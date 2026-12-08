package com.work.assistant.biz.note.service;

import com.work.assistant.biz.note.metadata.NoteResponse;
import com.work.assistant.biz.note.metadata.NoteSaveRequest;
import com.work.assistant.biz.note.model.Note;
import com.work.assistant.biz.note.repository.NoteRepository;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * 工作笔记服务。
 *
 * @author work-assistant
 */
@Service
public class NoteService {

  private static final DateTimeFormatter DATE_TIME_FORMATTER =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

  private final NoteRepository repository;

  public NoteService(NoteRepository repository) {
    this.repository = repository;
  }

  /**
   * 查询当前用户全部笔记（按更新时间倒序）。
   */
  public List<NoteResponse> list(String owner) {
    return repository.findByOwnerOrderByUpdatedAtDesc(owner).stream()
        .map(this::toResponse)
        .toList();
  }

  /**
   * 新增或修改笔记。
   */
  @Transactional(rollbackOn = Exception.class)
  public NoteResponse save(NoteSaveRequest request, String owner) {
    if (isBlank(request.getTitle())) {
      throw new IllegalArgumentException("标题不能为空");
    }

    Note note;
    boolean creating = isBlank(request.getId());
    if (creating) {
      note = new Note();
      note.setOwner(owner);
      note.setCreatedAt(LocalDateTime.now());
    } else {
      note = repository.findById(request.getId())
          .filter(n -> owner.equals(n.getOwner()))
          .orElseThrow(() -> new IllegalArgumentException("笔记不存在或无权访问"));
    }

    note.setTitle(request.getTitle().trim());
    note.setContent(request.getContent());
    note.setCategory(isBlank(request.getCategory()) ? "其他" : request.getCategory().trim());
    note.setUpdatedAt(LocalDateTime.now());

    return toResponse(repository.save(note));
  }

  /**
   * 删除笔记。
   */
  @Transactional(rollbackOn = Exception.class)
  public void delete(String id, String owner) {
    if (isBlank(id)) {
      return;
    }
    repository.findById(id)
        .filter(n -> owner.equals(n.getOwner()))
        .ifPresent(repository::delete);
  }

  private NoteResponse toResponse(Note note) {
    NoteResponse response = new NoteResponse();
    response.setId(note.getId());
    response.setTitle(note.getTitle());
    response.setContent(note.getContent());
    response.setCategory(note.getCategory());
    if (note.getCreatedAt() != null) {
      response.setCreatedAt(note.getCreatedAt().format(DATE_TIME_FORMATTER));
    }
    if (note.getUpdatedAt() != null) {
      response.setUpdatedAt(note.getUpdatedAt().format(DATE_TIME_FORMATTER));
    }
    return response;
  }

  private boolean isBlank(String value) {
    return value == null || value.trim().isEmpty();
  }
}
