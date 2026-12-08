package com.work.assistant.biz.monitor.repository;

import com.work.assistant.biz.monitor.model.RateLimitBlock;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * 限流黑名单仓库。
 *
 * @author work-assistant
 */
@Repository
public interface RateLimitBlockRepository extends JpaRepository<RateLimitBlock, String> {

  /**
   * 查询全部黑名单条目（按创建时间倒序）。
   */
  List<RateLimitBlock> findAllByOrderByCreatedAtDesc();

  /**
   * 查询指定类型下仍生效的黑名单条目（供限流拦截器实时判定）。
   *
   * @param targetType 目标类型 USER / IP
   */
  List<RateLimitBlock> findByTargetTypeAndEnabledTrue(String targetType);

  /**
   * 判断指定类型与目标值是否已被拉黑。
   */
  boolean existsByTargetTypeAndTargetValueAndEnabledTrue(String targetType, String targetValue);
}
