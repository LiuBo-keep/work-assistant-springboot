package com.work.assistant.scheduled.hrms.job;

import com.work.assistant.biz.hrms.model.hrms.HrmsCardRecord;
import com.work.assistant.biz.hrms.model.hrms.HrmsNotifyConfig;
import com.work.assistant.biz.hrms.repository.HrmsCardRecordRepository;
import com.work.assistant.biz.hrms.repository.HrmsNotifyConfigRepository;
import com.work.assistant.common.hrms.CheckInType;
import com.work.assistant.external.notify.enums.NotifyType;
import com.work.assistant.external.notify.manager.NotifyManager;
import com.work.assistant.external.notify.model.NotifyRequest;
import java.time.LocalDate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 打卡成功通知定时任务。
 *
 * <p>在约定时间检查员工是否已完成打卡，仅在检测到打卡记录时发送"打卡成功"通知，
 * 未打卡时不做任何操作。
 *
 * @author work-assistant
 */
@Slf4j
@Component
public class HrmsCheckInNotificationJob {

  /**
   * 通知管理器
   */
  private final NotifyManager notifyManager;

  /**
   * 打卡记录Repository
   */
  private final HrmsCardRecordRepository hrmsCardRecordRepository;
  private final HrmsNotifyConfigRepository hrmsNotifyConfigRepository;

  public HrmsCheckInNotificationJob(
      NotifyManager notifyManager,
      HrmsCardRecordRepository hrmsCardRecordRepository, HrmsNotifyConfigRepository hrmsNotifyConfigRepository) {

    this.notifyManager = notifyManager;
    this.hrmsCardRecordRepository = hrmsCardRecordRepository;
    this.hrmsNotifyConfigRepository = hrmsNotifyConfigRepository;
  }

  /**
   * 上班打卡成功通知
   */
  public void morningCheckInNotification(String owner) {

    notifyIfCheckedIn(
        owner,
        CheckInType.CHECK_IN_AT_WORK,
        "上班打卡成功"
    );
  }

  /**
   * 下班打卡成功通知
   */
  public void afternoonCheckInNotification(String owner) {

    notifyIfCheckedIn(
        owner,
        CheckInType.CHECK_OUT_AT_WORK,
        "下班打卡成功"
    );
  }

  /**
   * 测试用：检测当天某类型打卡记录，若已打卡且未通知则推送打卡成功通知。
   *
   * @return true 表示已推送通知；false 表示未打卡或已通知过（无需推送）。
   */
  public boolean checkAndNotify(String owner, CheckInType checkInType, String title) {
    return notifyIfCheckedIn(owner, checkInType, title);
  }

  /**
   * 打卡成功通知
   * <p>
   * 逻辑（仅当用户完成打卡后才发送通知，未打卡不做任何操作）：
   * 1. 查询今日是否已打卡
   * 2. 未打卡 -> 直接返回，不发送任何通知
   * 3. 已打卡且尚未通知 -> 发送"打卡成功"通知，并标记为已通知（避免重复发送）
   */
  private boolean notifyIfCheckedIn(String owner, CheckInType checkInType,
                                    String title) {

    try {

      HrmsNotifyConfig config = hrmsNotifyConfigRepository.findByOwnerAndEnabledTrue(owner);
      if (config == null) {
        return false;
      }

      LocalDate today = LocalDate.now();

      // 查询当天打卡记录
      HrmsCardRecord hrmsCardRecord = hrmsCardRecordRepository.findByOwnerAndClockInDateAndClockInType(owner, today, checkInType);

      // 未打卡：不做任何操作
      if (hrmsCardRecord == null) {
        return false;
      }

      // 已打卡但已发送过通知：跳过，避免重复
      if (Boolean.TRUE.equals(hrmsCardRecord.getNotified())) {
        return false;
      }

      // 构建打卡成功通知请求
      NotifyRequest notifyRequest = buildNotifyRequest(owner, checkInType, title);

      // 执行通知
      notifyManager.notify(notifyRequest);

      // 标记已通知
      hrmsCardRecord.setNotified(Boolean.TRUE);
      hrmsCardRecordRepository.save(hrmsCardRecord);

      log.info("check in success notification sent, owner={}, type={}", owner, checkInType);
      return true;
    } catch (Exception e) {
      log.error("check in notification error, owner={}, type={}", owner, checkInType, e);
      return false;
    }
  }

  /**
   * 构建通知请求
   */
  private NotifyRequest buildNotifyRequest(
      String owner,
      CheckInType checkInType,
      String title) {

    NotifyRequest notifyRequest = new NotifyRequest();

    /**
     * 后续可扩展：
     *      企业微信
     *      PushPlus
     *      Telegram
     */
    notifyRequest.setNotifyType(
        NotifyType.DING_TALK
    );

    notifyRequest.setOwner(owner);

    notifyRequest.setTitle(title);

    notifyRequest.setContent(
        buildMarkdownContent(checkInType)
    );

    return notifyRequest;
  }

  /**
   * 构建 Markdown 通知内容
   * <p>
   * 钉钉推荐使用 markdown
   */
  private String buildMarkdownContent(
      CheckInType checkInType) {

    StringBuilder builder = new StringBuilder();

    builder.append("## HRMS 打卡通知")
        .append("\n\n");

    builder.append("> 日期：")
        .append(LocalDate.now())
        .append("\n\n");

    if (CheckInType.CHECK_IN_AT_WORK.equals(checkInType)) {

      builder.append("### 上班打卡成功")
          .append("\n\n")
          .append("- 已检测到上班打卡记录")
          .append("\n")
          .append("- 打卡完成")
          .append("\n");

    } else {
      builder.append("### 下班打卡成功")
          .append("\n\n")
          .append("- 已检测到下班打卡记录")
          .append("\n")
          .append("- 打卡完成")
          .append("\n");
    }

    return builder.toString();
  }
}