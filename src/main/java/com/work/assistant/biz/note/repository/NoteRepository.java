package com.work.assistant.biz.note.repository;

import com.work.assistant.biz.note.model.Note;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * 工作笔记仓储。
 *
 * @author work-assistant
 */
@Repository
public interface NoteRepository extends JpaRepository<Note, String> {

  /**
   * 查询指定用户的全部笔记（按更新时间倒序）。
   *
   * @param owner 所属用户
   * @return 笔记列表
   */
  List<Note> findByOwnerOrderByUpdatedAtDesc(String owner);
}
