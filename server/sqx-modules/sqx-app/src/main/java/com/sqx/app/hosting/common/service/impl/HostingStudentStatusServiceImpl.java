package com.sqx.app.hosting.common.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.app.hosting.common.service.HostingClassScheduleService;
import com.sqx.app.hosting.common.service.HostingStudentStatusService;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.enums.AttendanceStatus;
import com.sqx.app.hosting.enums.BillStatus;
import com.sqx.app.hosting.enums.LeaveStatus;
import com.sqx.app.hosting.enums.StudentStatus;
import com.sqx.common.core.exception.BizException;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 学员状态解析服务实现。
 */
@Service
public class HostingStudentStatusServiceImpl implements HostingStudentStatusService {

    private static final int CONTRACT_ACTIVE = 2;
    /** 与 HostingRenewalBillService.FEE_TYPE_RENEW 一致：提前续费待缴单 */
    private static final String FEE_TYPE_RENEW = "续费";
    /** 跨天补离托时，最多回溯未签退入托记录的天数 */
    private static final int OPEN_CHECKIN_LOOKBACK_DAYS = 7;

    @Resource
    private IBillOrderService billOrderService;
    @Resource
    private IStudentContractService studentContractService;
    @Resource
    private IAttendanceRecordService attendanceRecordService;
    @Resource
    private ILeaveRequestService leaveRequestService;
    @Resource
    private HostingClassScheduleService hostingClassScheduleService;

    @Override
    public StudentStatus resolve(StudentProfile student, LocalDate date,
                                 AttendanceRecord attendance, LeaveRequest pendingLeave) {
        if (student == null) {
            return StudentStatus.NOT_ENROLLED;
        }
        if (!hasContract(student.getId())) {
            return StudentStatus.NOT_ENROLLED;
        }
        if (hasUnpaidBill(student.getId()) || !hasActiveContract(student.getId())) {
            return StudentStatus.UNPAID;
        }
        if (pendingLeave != null) {
            if (LeaveStatus.PENDING.getCode().equals(pendingLeave.getStatus())) {
                return StudentStatus.LEAVE_PENDING;
            }
            if (LeaveStatus.APPROVED.getCode().equals(pendingLeave.getStatus())) {
                return StudentStatus.ON_LEAVE;
            }
        }
        if (attendance == null) {
            return resolveNoAttendanceStatus(student, date);
        }
        if (AttendanceStatus.ABSENT.getCode().equals(attendance.getStatus())) {
            return StudentStatus.ABSENT;
        }
        if (AttendanceStatus.LEAVE.getCode().equals(attendance.getStatus())
                || AttendanceStatus.SICK_LEAVE.getCode().equals(attendance.getStatus())) {
            return StudentStatus.ON_LEAVE;
        }
        if (AttendanceStatus.CHECKED_OUT.getCode().equals(attendance.getStatus())) {
            if (attendance.getOvertimeMinutes() != null && attendance.getOvertimeMinutes() > 0) {
                return StudentStatus.OVERTIME;
            }
            return StudentStatus.CHECKED_OUT;
        }
        if (AttendanceStatus.CHECKED_IN.getCode().equals(attendance.getStatus())) {
            if (student.getClassId() != null && date.equals(LocalDate.now())) {
                int overtime = hostingClassScheduleService.calculateOvertimeMinutes(
                        student.getClassId(), LocalDateTime.now());
                if (overtime > 0) {
                    return StudentStatus.OVERTIME;
                }
            }
            return StudentStatus.CHECKED_IN;
        }
        return resolveNoAttendanceStatus(student, date);
    }

    @Override
    public boolean hasContract(Long studentId) {
        return studentContractService.count(new LambdaQueryWrapper<StudentContract>()
                .eq(StudentContract::getStudentId, studentId)) > 0;
    }

    @Override
    public boolean hasActiveContract(Long studentId) {
        StudentContract contract = studentContractService.getOne(new LambdaQueryWrapper<StudentContract>()
                .eq(StudentContract::getStudentId, studentId)
                .last("limit 1"));
        if (contract == null) {
            return false;
        }
        if (!Objects.equals(CONTRACT_ACTIVE, contract.getStatus())) {
            return false;
        }
        return contract.getExpireDate() == null || !contract.getExpireDate().isBefore(LocalDate.now());
    }

    @Override
    public boolean hasUnpaidBill(Long studentId) {
        if (studentId == null) {
            return false;
        }
        LambdaQueryWrapper<BillOrder> wrapper = new LambdaQueryWrapper<BillOrder>()
                .eq(BillOrder::getStudentId, studentId)
                .eq(BillOrder::getStatus, BillStatus.PENDING.getCode());
        // 合约仍有效时：提前续费待缴单不视为欠费（不影响「未缴费」状态与签到/请假门禁）
        if (hasActiveContract(studentId)) {
            wrapper.and(w -> w.isNull(BillOrder::getFeeType)
                    .or()
                    .ne(BillOrder::getFeeType, FEE_TYPE_RENEW));
        }
        return billOrderService.count(wrapper) > 0;
    }

    @Override
    public AttendanceRecord getTodayAttendance(Long studentId, LocalDate date) {
        return attendanceRecordService.getOne(new LambdaQueryWrapper<AttendanceRecord>()
                .eq(AttendanceRecord::getStudentId, studentId)
                .eq(AttendanceRecord::getAttendanceDate, date)
                .last("limit 1"));
    }

    @Override
    public AttendanceRecord findOpenCheckedInAttendance(Long studentId) {
        if (studentId == null) {
            return null;
        }
        LocalDate from = LocalDate.now().minusDays(OPEN_CHECKIN_LOOKBACK_DAYS);
        return attendanceRecordService.getOne(new LambdaQueryWrapper<AttendanceRecord>()
                .eq(AttendanceRecord::getStudentId, studentId)
                .eq(AttendanceRecord::getStatus, AttendanceStatus.CHECKED_IN.getCode())
                .ge(AttendanceRecord::getAttendanceDate, from)
                .orderByDesc(AttendanceRecord::getAttendanceDate)
                .orderByDesc(AttendanceRecord::getId)
                .last("limit 1"));
    }

    @Override
    public LeaveRequest getPendingLeave(Long studentId, LocalDate date) {
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.plusDays(1).atStartOfDay().minusSeconds(1);
        return leaveRequestService.getOne(new LambdaQueryWrapper<LeaveRequest>()
                .eq(LeaveRequest::getStudentId, studentId)
                .in(LeaveRequest::getStatus, LeaveStatus.PENDING.getCode(), LeaveStatus.APPROVED.getCode())
                .le(LeaveRequest::getStartTime, dayEnd)
                .ge(LeaveRequest::getEndTime, dayStart)
                .orderByDesc(LeaveRequest::getCreateTime)
                .last("limit 1"));
    }

    @Override
    public LeaveRequest getCurrentLeave(Long studentId) {
        if (studentId == null) {
            return null;
        }
        LocalDateTime now = LocalDateTime.now();
        return leaveRequestService.getOne(new LambdaQueryWrapper<LeaveRequest>()
                .eq(LeaveRequest::getStudentId, studentId)
                .in(LeaveRequest::getStatus, LeaveStatus.PENDING.getCode(), LeaveStatus.APPROVED.getCode())
                .le(LeaveRequest::getStartTime, now)
                .ge(LeaveRequest::getEndTime, now)
                .orderByDesc(LeaveRequest::getStartTime)
                .last("limit 1"));
    }

    @Override
    public void fillCurrentLeaveInfo(com.sqx.app.hosting.domain.vo.StudentDetailVo vo, Long studentId) {
        if (vo == null || studentId == null) {
            return;
        }
        LeaveRequest leave = getPendingLeave(studentId, LocalDate.now());
        if (leave == null) {
            return;
        }
        vo.setCurrentLeaveStartTime(leave.getStartTime());
        vo.setCurrentLeaveEndTime(leave.getEndTime());
        vo.setCurrentLeaveType(leave.getLeaveType());
        vo.setCurrentLeaveTypeText(resolveLeaveTypeText(leave.getLeaveType()));
    }

    private String resolveLeaveTypeText(Integer leaveType) {
        if (Objects.equals(leaveType, 1)) {
            return "事假";
        }
        if (Objects.equals(leaveType, 2)) {
            return "病假";
        }
        return "其他";
    }

    @Override
    public StudentStatus resolveToday(StudentProfile student) {
        if (student == null) {
            return StudentStatus.NOT_ENROLLED;
        }
        LocalDate today = LocalDate.now();
        AttendanceRecord attendance = getTodayAttendance(student.getId(), today);
        LeaveRequest pendingLeave = getPendingLeave(student.getId(), today);
        return resolve(student, today, attendance, pendingLeave);
    }

    @Override
    public void validateLeaveWithinContract(Long studentId, LocalDateTime startTime, LocalDateTime endTime) {
        if (studentId == null || startTime == null || endTime == null) {
            throw new IllegalArgumentException("请假时间不能为空");
        }
        if (!hasContract(studentId)) {
            throw new BizException("学员未绑定托管套餐，无法提交请假");
        }
        if (hasUnpaidBill(studentId)) {
            throw new BizException("学员存在待缴费用，暂不可提交请假");
        }
        StudentContract contract = studentContractService.getOne(new LambdaQueryWrapper<StudentContract>()
                .eq(StudentContract::getStudentId, studentId)
                .last("limit 1"));
        if (contract == null || !Objects.equals(CONTRACT_ACTIVE, contract.getStatus())) {
            throw new BizException("学员托管套餐未生效或已过期，无法提交请假");
        }
        LocalDate leaveStart = startTime.toLocalDate();
        LocalDate leaveEnd = endTime.toLocalDate();
        LocalDate today = LocalDate.now();
        if (contract.getExpireDate() != null && contract.getExpireDate().isBefore(today)) {
            throw new BizException("学员托管套餐已过期，无法提交请假");
        }
        if (contract.getStartDate() != null && leaveStart.isBefore(contract.getStartDate())) {
            throw new BizException("请假开始时间早于套餐服务开始日期");
        }
        if (contract.getExpireDate() != null && leaveEnd.isAfter(contract.getExpireDate())) {
            throw new BizException("请假结束时间超出套餐服务截止日期");
        }
    }

    @Override
    public void validatePickupWithinContract(Long studentId) {
        if (studentId == null) {
            throw new IllegalArgumentException("学员不能为空");
        }
        if (!hasContract(studentId)) {
            throw new BizException("学员未绑定托管套餐，无法发起离托");
        }
        if (!hasActiveContract(studentId)) {
            throw new BizException("学员托管套餐未生效或已过期，无法发起离托");
        }
    }

    private StudentStatus resolveNoAttendanceStatus(StudentProfile student, LocalDate date) {
        LocalDate today = LocalDate.now();
        if (date.isAfter(today)) {
            return StudentStatus.PENDING_CHECKIN;
        }
        if (date.isBefore(today)) {
            return StudentStatus.ABSENT;
        }
        Long classId = student.getClassId();
        if (classId == null) {
            return StudentStatus.PENDING_CHECKIN;
        }
        LocalDateTime now = LocalDateTime.now();
        if (hostingClassScheduleService.isBeforeClassStart(classId, now)) {
            return StudentStatus.PENDING_CHECKIN;
        }
        if (hostingClassScheduleService.isDuringClassTime(classId, now)) {
            return StudentStatus.ABSENT;
        }
        if (hostingClassScheduleService.isPastClassEnd(classId, now)) {
            return StudentStatus.CHECKED_OUT;
        }
        return StudentStatus.PENDING_CHECKIN;
    }
}
