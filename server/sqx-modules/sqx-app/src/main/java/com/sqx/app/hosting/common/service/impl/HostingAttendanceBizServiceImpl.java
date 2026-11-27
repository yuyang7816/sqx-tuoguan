package com.sqx.app.hosting.common.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.app.hosting.common.service.HostingAttendanceBizService;
import com.sqx.app.hosting.common.service.HostingAttendanceEventService;
import com.sqx.app.hosting.common.service.HostingClassScheduleService;
import com.sqx.app.hosting.db.service.IAttendanceRecordService;
import com.sqx.app.hosting.db.service.IStudentProfileService;
import com.sqx.app.hosting.domain.entity.AttendanceRecord;
import com.sqx.app.hosting.domain.entity.StudentProfile;
import com.sqx.app.hosting.enums.AttendanceEventType;
import com.sqx.app.hosting.enums.AttendanceStatus;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.app.hosting.enums.LeaveType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 考勤业务联动服务实现。
 */
@Service
public class HostingAttendanceBizServiceImpl implements HostingAttendanceBizService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    @Resource
    private IAttendanceRecordService attendanceRecordService;
    @Resource
    private IStudentProfileService studentProfileService;
    @Resource
    private HostingAttendanceEventService hostingAttendanceEventService;
    @Resource
    private HostingClassScheduleService hostingClassScheduleService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AttendanceRecord checkIn(StudentProfile student, Long classId, Long teacherUserId, LocalDate date) {
        AttendanceRecord record = getOrCreate(student, classId, date, teacherUserId);
        record.setStatus(AttendanceStatus.CHECKED_IN.getCode());
        record.setCheckInTime(LocalDateTime.now());
        record.setConfirmTeacherId(teacherUserId);
        attendanceRecordService.saveOrUpdate(record);
        student.setStatus(1);
        studentProfileService.updateById(student);
        hostingAttendanceEventService.record(student.getId(), classId, date, AttendanceEventType.CHECK_IN,
                "学员已入托", "签到时间 " + LocalDateTime.now().format(TIME_FORMATTER),
                "attendance", record.getId(), teacherUserId, HostingRoleType.TEACHER);
        return record;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AttendanceRecord checkOut(StudentProfile student, Long classId, Long operatorUserId, LocalDate date,
                                     Integer operatorRole, boolean parentOperate) {
        AttendanceRecord record = getOrCreate(student, classId, date, operatorUserId);
        LocalDateTime now = LocalDateTime.now();
        record.setStatus(AttendanceStatus.CHECKED_OUT.getCode());
        record.setCheckOutTime(now);
        // 跨天补离托不按「今天」课表算超时，避免隔夜误判成超大超时分钟数
        int overtime = 0;
        if (date == null || !date.isBefore(now.toLocalDate())) {
            overtime = hostingClassScheduleService.calculateOvertimeMinutes(classId, now);
        }
        record.setOvertimeMinutes(overtime > 0 ? overtime : null);
        attendanceRecordService.saveOrUpdate(record);
        student.setStatus(2);
        studentProfileService.updateById(student);
        HostingRoleType role = parentOperate ? HostingRoleType.PARENT : HostingRoleType.TEACHER;
        String content = "离校时间 " + now.format(TIME_FORMATTER);
        if (overtime > 0) {
            content += "，超时 " + overtime + " 分钟";
            hostingAttendanceEventService.record(student.getId(), classId, date, AttendanceEventType.OVERTIME,
                    "接走超时", content, "attendance", record.getId(), operatorUserId, role);
        }
        hostingAttendanceEventService.record(student.getId(), classId, date, AttendanceEventType.CHECK_OUT,
                "学员已离校", content, "attendance", record.getId(), operatorUserId, role);
        return record;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AttendanceRecord markLeave(StudentProfile student, Long classId, Long teacherUserId, LocalDate date,
                                      Long leaveRequestId, Integer leaveType) {
        AttendanceRecord record = getOrCreate(student, classId, date, teacherUserId);
        Integer status = LeaveType.SICK.getCode().equals(leaveType)
                ? AttendanceStatus.SICK_LEAVE.getCode() : AttendanceStatus.LEAVE.getCode();
        record.setStatus(status);
        record.setLeaveRequestId(leaveRequestId);
        attendanceRecordService.saveOrUpdate(record);
        return record;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AttendanceRecord markAbsent(StudentProfile student, Long classId, LocalDate date) {
        AttendanceRecord record = getOrCreate(student, classId, date, null);
        record.setStatus(AttendanceStatus.ABSENT.getCode());
        attendanceRecordService.saveOrUpdate(record);
        hostingAttendanceEventService.record(student.getId(), classId, date, AttendanceEventType.ABSENT,
                "学员缺勤", "超过上课时间未签到且未请假", "attendance", record.getId(), null, null);
        return record;
    }

    private AttendanceRecord getOrCreate(StudentProfile student, Long classId, LocalDate date, Long teacherUserId) {
        AttendanceRecord record = attendanceRecordService.getOne(new LambdaQueryWrapper<AttendanceRecord>()
                .eq(AttendanceRecord::getStudentId, student.getId())
                .eq(AttendanceRecord::getAttendanceDate, date)
                .last("limit 1"));
        if (record == null) {
            record = new AttendanceRecord();
            record.setStudentId(student.getId());
            record.setClassId(classId);
            record.setAttendanceDate(date);
            record.setConfirmTeacherId(teacherUserId);
        }
        return record;
    }
}
