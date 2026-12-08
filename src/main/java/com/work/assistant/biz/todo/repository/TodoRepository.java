package com.work.assistant.biz.todo.repository;

import com.work.assistant.biz.todo.model.Todo;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * 待办事项仓储。
 *
 * @author work-assistant
 */
@Repository
public interface TodoRepository extends JpaRepository<Todo, String> {

  /**
   * 查询指定用户的全部待办（按创建时间倒序）。
   *
   * @param owner 所属用户
   * @return 待办列表
   */
  List<Todo> findByOwnerOrderByCreatedAtDesc(String owner);
}
