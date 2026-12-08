package com.work.assistant.biz.tool.repository;

import com.work.assistant.biz.tool.model.ToolCategory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * 工具收藏分类仓储
 *
 * @author work-assistant
 */
@Repository
public interface ToolCategoryRepository extends JpaRepository<ToolCategory, String> {

  /**
   * 查询指定用户的全部分类（按排序号升序）。
   *
   * @param owner 所属用户
   * @return 分类列表
   */
  List<ToolCategory> findByOwnerOrderBySortOrderAsc(String owner);

  /**
   * 按所属用户 + 名称精确查找分类（用于重名校验）。
   *
   * @param owner 所属用户
   * @param name  分类名称
   * @return 匹配的分类，无则 {@code null}
   */
  ToolCategory findByOwnerAndName(String owner, String name);
}
