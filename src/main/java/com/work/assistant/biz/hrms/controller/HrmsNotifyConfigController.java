package com.work.assistant.biz.hrms.controller;

import com.work.assistant.biz.hrms.manager.HrmsCardRecordPullManager;
import com.work.assistant.biz.hrms.metadata.HrmsNotifyConfigQueryResponse;
import com.work.assistant.biz.hrms.metadata.HrmsNotifyConfigSaveRequest;
import com.work.assistant.biz.hrms.metadata.HrmsTestPullResponse;
import com.work.assistant.biz.hrms.service.HrmsNotifyConfigService;
import com.work.assistant.common.hrms.CheckInType;
import com.work.assistant.config.ratelimit.RateLimit;
import com.work.assistant.scheduled.hrms.job.HrmsCheckInNotificationJob;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * hr通知配置控制器
 *
 * @author aidan.liu
 */
@RestController
@RequestMapping("/api/v1/hrms/notify-config")
public class HrmsNotifyConfigController {

  private final HrmsNotifyConfigService hrmsNotifyConfigService;
  private final HrmsCardRecordPullManager hrmsCardRecordPullManager;
  private final HrmsCheckInNotificationJob hrmsCheckInNotificationJob;

  public HrmsNotifyConfigController(HrmsNotifyConfigService hrmsNotifyConfigService,
                                    HrmsCardRecordPullManager hrmsCardRecordPullManager,
                                    HrmsCheckInNotificationJob hrmsCheckInNotificationJob) {
    this.hrmsNotifyConfigService = hrmsNotifyConfigService;
    this.hrmsCardRecordPullManager = hrmsCardRecordPullManager;
    this.hrmsCheckInNotificationJob = hrmsCheckInNotificationJob;
  }

  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @PostMapping("/save")
  public void save(@RequestAttribute("authUserName") String owner,
                   @RequestBody HrmsNotifyConfigSaveRequest request) {
    hrmsNotifyConfigService.save(request, owner);
  }

  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @PostMapping("/query")
  public HrmsNotifyConfigQueryResponse query(@RequestAttribute("authUserName") String owner) {
    return hrmsNotifyConfigService.query(owner);
  }

  /**
   * 测试：主动拉取当天打卡记录，若已打卡则推送打卡成功通知。
   */
  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @PostMapping("/test-pull")
  public HrmsTestPullResponse testPull(@RequestAttribute("authUserName") String owner) {
    // 主动拉取上班、下班打卡记录（不等待，避免阻塞用户）
    hrmsCardRecordPullManager.pull(owner, CheckInType.CHECK_IN_AT_WORK, false);
    hrmsCardRecordPullManager.pull(owner, CheckInType.CHECK_OUT_AT_WORK, false);

    // 检测并推送打卡成功通知
    HrmsTestPullResponse response = new HrmsTestPullResponse();
    response.setMorningNotified(
        hrmsCheckInNotificationJob.checkAndNotify(owner, CheckInType.CHECK_IN_AT_WORK, "上班打卡成功")
    );
    response.setAfternoonNotified(
        hrmsCheckInNotificationJob.checkAndNotify(owner, CheckInType.CHECK_OUT_AT_WORK, "下班打卡成功")
    );
    return response;
  }
}
