package com.work.assistant.biz.hrms.repository;

import com.work.assistant.biz.hrms.model.hrms.HrmsNotifyConfig;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

/**
 * @author aidan.liu
 */
@Repository
public interface HrmsNotifyConfigRepository extends JpaRepository<HrmsNotifyConfig, String> {

  /**
   * 获取指定用户当前启用的通知配置。
   *
   * @param owner 所属用户
   * @return 启用中的配置；无配置或未启用时返回 {@code null}
   */
  HrmsNotifyConfig findByOwnerAndEnabledTrue(String owner);

  /**
   * 查询所有启用了通知配置的用户名（去重），用于定时任务遍历。
   *
   * @return 启用配置的用户名列表
   */
  @Query("select distinct c.owner from HrmsNotifyConfig c where c.enabled = true")
  List<String> findEnabledOwners();
}
