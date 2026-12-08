package com.work.assistant.biz.hrms.controller;

import com.work.assistant.biz.hrms.metadata.HrmsCardRecordPageRequest;
import com.work.assistant.biz.hrms.metadata.HrmsCardRecordPageResponse;
import com.work.assistant.biz.hrms.metadata.HrmsCardRecordRefreshRequest;
import com.work.assistant.biz.hrms.service.HrmsCardRecordService;
import com.work.assistant.common.response.PageResponse;
import com.work.assistant.config.ratelimit.RateLimit;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * hr打卡记录控制器
 *
 * @author aidan.liu
 */
@RestController
@RequestMapping("/api/v1/hrms/card-record")
public class HrmsCardRecordController {

  public final HrmsCardRecordService hrmsCardRecordService;

  public HrmsCardRecordController(HrmsCardRecordService hrmsCardRecordService) {
    this.hrmsCardRecordService = hrmsCardRecordService;
  }

  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @PostMapping("/page")
  public PageResponse<HrmsCardRecordPageResponse> page(
      @RequestAttribute("authUserName") String owner,
      @RequestParam("pageSize") Integer pageSize,
      @RequestParam("pageNumber") Integer pageNumber,
      @RequestBody HrmsCardRecordPageRequest pageRequest) {
    return hrmsCardRecordService.page(pageNumber, pageSize, pageRequest, owner);
  }

  @RateLimit(limit = 10, window = 1, message = "操作过于频繁，请稍后再试")
  @PostMapping("/refresh")
  public void refresh(
      @RequestAttribute("authUserName") String owner,
      @RequestBody HrmsCardRecordRefreshRequest pageRequest) {
    hrmsCardRecordService.refresh(pageRequest, owner);
  }
}
