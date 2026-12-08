package com.work.assistant.biz.hrms.repository;

import com.work.assistant.biz.hrms.model.hrms.HrmsCardRecord;
import com.work.assistant.common.hrms.CheckInType;

import java.time.LocalDate;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * hr打卡记录仓库
 *
 * @author aidan.liu
 */
@Repository
public interface HrmsCardRecordRepository extends JpaRepository<HrmsCardRecord, String> {


    HrmsCardRecord findByClockInDateAndClockInType(LocalDate date, CheckInType checkInType);

    /**
     * 查询指定用户某天某类型的打卡记录。
     *
     * @param owner       所属用户
     * @param date        打卡日期
     * @param checkInType 打卡类型
     * @return 打卡记录，无则 {@code null}
     */
    HrmsCardRecord findByOwnerAndClockInDateAndClockInType(String owner, LocalDate date, CheckInType checkInType);
}
