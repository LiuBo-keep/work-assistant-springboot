package com.work.assistant.biz.hrms.manager;

import com.work.assistant.biz.hrms.model.hrms.HrmsCardRecord;
import com.work.assistant.biz.hrms.model.hrms.HrmsNotifyConfig;
import com.work.assistant.biz.hrms.repository.HrmsCardRecordRepository;
import com.work.assistant.biz.hrms.repository.HrmsNotifyConfigRepository;
import com.work.assistant.common.hrms.CheckInType;
import com.work.assistant.common.utils.DateUtils;
import com.work.assistant.external.hrms.HrmsRestManager;
import com.work.assistant.external.hrms.metadata.HrmsCardRecordResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * 打卡记录拉取管理器。
 *
 * <p>负责从 HRMS 外部接口拉取员工打卡记录并写入本地库，内部使用可重入锁
 * 保证并发拉取时的幂等与串行化，避免重复拉取。
 *
 * @author work-assistant
 */
@Slf4j
@Component
public class HrmsCardRecordPullManager {

  private static final ReentrantLock lock = new ReentrantLock();

  /**
   * 下班阙值时间
   */
  private static final LocalTime OFF_DUTY_TIME = LocalTime.of(17, 30);

  private final HrmsRestManager hrmsRestManager;
  private final HrmsCardRecordRepository hrmsCardRecordRepository;
  private final HrmsNotifyConfigRepository hrmsNotifyConfigRepository;

  public HrmsCardRecordPullManager(HrmsRestManager hrmsRestManager,
                                   HrmsCardRecordRepository hrmsCardRecordRepository,
                                   HrmsNotifyConfigRepository hrmsNotifyConfigRepository) {
    this.hrmsRestManager = hrmsRestManager;
    this.hrmsCardRecordRepository = hrmsCardRecordRepository;
    this.hrmsNotifyConfigRepository = hrmsNotifyConfigRepository;
  }

  /**
   * 上午拉取（指定用户）
   */
  public void pullMorning(String owner) {
    pull(owner, CheckInType.CHECK_IN_AT_WORK, false);
  }

  /**
   * 下午拉取（指定用户）
   */
  public void pullAfternoon(String owner) {
    LocalTime now = LocalTime.now();
    if (now.isAfter(OFF_DUTY_TIME)) {
      pull(owner, CheckInType.CHECK_OUT_AT_WORK, false);
    }
  }

  /**
   * 拉取指定用户的打卡记录（不等待，供定时任务遍历多个用户时使用）。
   */
  public void pull(String owner, CheckInType checkInType, boolean delay) {

    try {
      lock.lock();
      if (delay) {
        TimeUnit.SECONDS.sleep(30);
      }
      HrmsNotifyConfig config = hrmsNotifyConfigRepository.findByOwnerAndEnabledTrue(owner);
      if (config == null) {
        return;
      }

      LocalDate today = LocalDate.now();

      // 幂等检查（限定当前用户）
      HrmsCardRecord existRecord =
          hrmsCardRecordRepository.findByOwnerAndClockInDateAndClockInType(owner, today, checkInType);

      if (existRecord != null) {
        log.info("card record already exists, owner={}, date={}, type={}", owner, today, checkInType);
        return;
      }

      HrmsCardRecordResponse response =
          hrmsRestManager.queryCardRecord(
              config.getHrmsUrl(),
              config.getHrmsToken()
          );

      if (response == null) {
        log.warn("query hrms card record response is null, owner={}", owner);
        return;
      }

      HrmsCardRecord record = buildRecord(response, checkInType, owner);

      // 只处理当天数据
      if (record.getClockInTime() == null
          || !record.getClockInTime().toLocalDate().equals(LocalDate.now())) {
        return;
      }

      if (CheckInType.CHECK_OUT_AT_WORK.equals(checkInType)) {
        HrmsCardRecord hrmsCardRecord =
            hrmsCardRecordRepository.findByOwnerAndClockInDateAndClockInType(owner, LocalDate.now(), CheckInType.CHECK_IN_AT_WORK);
        if (ObjectUtils.isNotEmpty(hrmsCardRecord) &&
            sameMinute(hrmsCardRecord.getClockInTime(), record.getClockInTime())) {
          return;
        }
      }

      hrmsCardRecordRepository.save(record);

      log.info("save hrms card record success, owner={}, type={}, employeeId={}",
          owner,
          checkInType,
          record.getEmployeeId());

    } catch (Exception e) {
      log.error("pull hrms card record error, owner={}", owner, e);
    } finally {
      lock.unlock();
    }
  }

  /**
   * DTO -> Entity
   */
  private HrmsCardRecord buildRecord(HrmsCardRecordResponse response,
                                     CheckInType checkInType,
                                     String owner) {

    HrmsCardRecord record = new HrmsCardRecord();

    record.setId(UUID.randomUUID().toString());
    record.setEmployeeId(response.getEmployeeId());
    record.setCnName(response.getCnName());
    record.setEnName(response.getEnName());
    record.setClockInType(checkInType);
    record.setOwner(owner);

    if (StringUtils.isNotBlank(response.getClockInTime())) {

      LocalDateTime clockInTime =
          DateUtils.stringToLocalDateTime(
              response.getClockInTime(),
              DateUtils.DATE_FORMAT_TIME_01
          );

      record.setClockInTime(clockInTime);

      if (clockInTime != null) {
        record.setClockInDate(clockInTime.toLocalDate());
      }
    }

    return record;
  }

  private boolean sameMinute(LocalDateTime t1, LocalDateTime t2) {
    return t1.truncatedTo(ChronoUnit.MINUTES)
        .equals(t2.truncatedTo(ChronoUnit.MINUTES));
  }
}
