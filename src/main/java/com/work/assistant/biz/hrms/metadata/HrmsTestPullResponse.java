package com.work.assistant.biz.hrms.metadata;

import lombok.Data;

/**
 * 测试拉取打卡记录并推送通知的响应结果。
 *
 * @author work-assistant
 */
@Data
public class HrmsTestPullResponse {

  /**
   * 是否推送了上班打卡成功通知
   */
  private Boolean morningNotified = Boolean.FALSE;

  /**
   * 是否推送了下班打卡成功通知
   */
  private Boolean afternoonNotified = Boolean.FALSE;
}
