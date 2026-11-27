package com.sqx.app.hosting.common.service;

import com.sqx.app.hosting.domain.entity.AttendanceRecord;
import com.sqx.app.hosting.domain.entity.LeaveRequest;
import com.sqx.app.hosting.domain.entity.StudentProfile;
import com.sqx.app.hosting.enums.StudentStatus;

import java.time.LocalDate;

/**
 * 学员状态解析服务。
 */
public interface HostingStudentStatusService {

    StudentStatus resolve(StudentProfile student, LocalDate date,
                          AttendanceRecord attendance, LeaveRequest pendingLeave);

    boolean hasContract(Long studentId);

    boolean hasActiveContract(Long studentId);

    /**
     * 是否存在会阻断服务的待缴账单。
     * 合约仍在有效期内时，费用类型为「续费」的提前续费待缴单不计入（当前周期已付清）。
     */
    boolean hasUnpaidBill(Long studentId);

    AttendanceRecord getTodayAttendance(Long studentId, LocalDate date);

    /**
     * 查询尚未离托的入托考勤（含跨天未签退），按考勤日倒序取最近一条。
     * 用于接送核验：昨天已入托未离托时，今天仍可确认接走。
     */
    AttendanceRecord findOpenCheckedInAttendance(Long studentId);

    LeaveRequest getPendingLeave(Long studentId, LocalDate date);

    /**
     * 查询学员当前有效请假（待审批/已通过且与当前时间重叠）。
     */
    LeaveRequest getCurrentLeave(Long studentId);

    void fillCurrentLeaveInfo(com.sqx.app.hosting.domain.vo.StudentDetailVo vo, Long studentId);

    StudentStatus resolveToday(StudentProfile student);

    /**
     * 校验请假时间段是否在学员有效托管套餐服务期内。
     */
    void validateLeaveWithinContract(Long studentId, java.time.LocalDateTime startTime, java.time.LocalDateTime endTime);

    /**
     * 校验学员是否在有效托管套餐内，未在套餐内不可发起离托/接送。
     */
    void validatePickupWithinContract(Long studentId);
}
