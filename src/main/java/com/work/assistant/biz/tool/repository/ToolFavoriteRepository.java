package com.work.assistant.biz.tool.repository;

import com.work.assistant.biz.tool.model.ToolFavorite;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * 工具收藏仓储
 *
 * @author work-assistant
 */
@Repository
public interface ToolFavoriteRepository extends JpaRepository<ToolFavorite, String> {

  /**
   * 查询指定用户的全部收藏（按排序号升序）。
   *
   * @param owner 所属用户
   * @return 收藏列表
   */
  List<ToolFavorite> findByOwnerOrderBySortOrderAsc(String owner);

  /**
   * 查询指定用户下归属某分类的收藏。
   *
   * @param owner      所属用户
   * @param categoryId 分类 id
   * @return 收藏列表
   */
  List<ToolFavorite> findByOwnerAndCategoryId(String owner, String categoryId);
}
