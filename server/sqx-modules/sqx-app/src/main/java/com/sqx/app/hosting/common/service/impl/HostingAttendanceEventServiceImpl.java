package com.sqx.app.hosting.common.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.app.hosting.common.service.HostingAttendanceEventService;
import com.sqx.app.hosting.common.service.HostingClassScheduleService;
import com.sqx.app.hosting.common.service.HostingStudentStatusService;
import com.sqx.app.hosting.db.service.IAttendanceDailyEventService;
import com.sqx.app.hosting.db.service.IAttendanceRecordService;
import com.sqx.app.hosting.db.service.ILeaveRequestService;
import com.sqx.app.hosting.db.service.IStudentProfileService;
import com.sqx.app.hosting.domain.entity.AttendanceDailyEvent;
import com.sqx.app.hosting.domain.entity.AttendanceRecord;
import com.sqx.app.hosting.domain.entity.LeaveRequest;
import com.sqx.app.hosting.domain.entity.OrgClassSchedule;
import com.sqx.app.hosting.domain.entity.StudentProfile;
import com.sqx.app.hosting.domain.vo.AttendanceDailyEventVo;
import com.sqx.app.hosting.domain.vo.AttendanceHistoryVo;
import com.sqx.app.hosting.enums.AttendanceEventType;
import com.sqx.app.hosting.enums.AttendanceStatus;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.app.hosting.enums.LeaveType;
import com.sqx.app.hosting.enums.StudentStatus;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 学员每日事件服务实现。
 */
@Service
public class HostingAttendanceEventServiceImpl implements HostingAttendanceEventService {

    private static final DateTimeFormatter DATE_LABEL_FORMATTER = DateTimeFormatter.ofPattern("MM月dd日");
    private static final DateTimeFormatter TIME_LABEL_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    @Resource
    private IAttendanceDailyEventService attendanceDailyEventService;
    @Resource
    private IAttendanceRecordService attendanceRecordService;
    @Resource
    private IStudentProfileService studentProfileService;
    @Resource
    private ILeaveRequestService leaveRequestService;
    @Resource
    private HostingStudentStatusService hostingStudentStatusService;
    @Resource
    private HostingClassScheduleService hostingClassScheduleService;

    @Override
    public void record(Long studentId, Long classId, LocalDate eventDate, AttendanceEventType eventType,
                       String title, String content, String bizType, Long bizId,
                       Long operatorUserId, HostingRoleType operatorRole) {
        AttendanceDailyEvent event = new AttendanceDailyEvent();
        event.setStudentId(studentId);
        event.setClassId(classId);
        event.setEventDate(eventDate);
        event.setEventTime(LocalDateTime.now());
        event.setEventType(eventType.getCode());
        event.setTitle(title);
        event.setContent(content);
        event.setBizType(bizType);
        event.setBizId(bizId);
        event.setOperatorUserId(operatorUserId);
        event.setOperatorRole(operatorRole == null ? null : operatorRole.getCode());
        attendanceDailyEventService.save(event);
    }

    @Override
    public List<AttendanceDailyEventVo> listEvents(Long studentId, LocalDate eventDate) {
        List<AttendanceDailyEvent> list = attendanceDailyEventService.list(new LambdaQueryWrapper<AttendanceDailyEvent>()
                .eq(AttendanceDailyEvent::getStudentId, studentId)
                .eq(AttendanceDailyEvent::getEventDate, eventDate)
                .orderByDesc(AttendanceDailyEvent::getEventTime));
        return list.stream().map(item -> {
            AttendanceDailyEventVo vo = new AttendanceDailyEventVo();
            BeanUtils.copyProperties(item, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    public List<AttendanceHistoryVo> listHistory(Long studentId, int limit) {
        return listHistory(studentId, limit, null);
    }

    @Override
    public List<AttendanceHistoryVo> listHistory(Long studentId, int limit, LocalDate excludeDate) {
        if (studentId == null || limit <= 0) {
            return new ArrayList<>();
        }
        StudentProfile student = studentProfileService.getById(studentId);
        if (student == null) {
            return new ArrayList<>();
        }
        LambdaQueryWrapper<AttendanceRecord> qw = new LambdaQueryWrapper<AttendanceRecord>()
                .eq(AttendanceRecord::getStudentId, studentId)
                .orderByDesc(AttendanceRecord::getAttendanceDate)
                .last("limit " + limit);
        if (excludeDate != null) {
            qw.ne(AttendanceRecord::getAttendanceDate, excludeDate);
        }
        List<AttendanceRecord> records = attendanceRecordService.list(qw);
        List<AttendanceHistoryVo> history = new ArrayList<>();
        for (AttendanceRecord record : records) {
            LeaveRequest pendingLeave = hostingStudentStatusService.getPendingLeave(studentId, record.getAttendanceDate());
            StudentStatus studentStatus = hostingStudentStatusService.resolve(
                    student, record.getAttendanceDate(), record, pendingLeave);
            AttendanceHistoryVo vo = new AttendanceHistoryVo();
            vo.setRecordId(record.getId());
            vo.setDate(record.getAttendanceDate());
            if (record.getAttendanceDate() != null) {
                vo.setDateLabel(record.getAttendanceDate().format(DATE_LABEL_FORMATTER));
            }
            vo.setCheckInTime(record.getCheckInTime());
            vo.setStudentStatus(studentStatus.getCode());
            vo.setStudentStatusText(resolveHistoryStatusText(student, record, studentStatus));
            if (isLeaveStatus(studentStatus)) {
                LeaveRequest leave = resolveLeaveForRecord(record, pendingLeave);
                if (leave != null) {
                    vo.setLeaveTypeText(resolveLeaveTypeText(leave.getLeaveType()));
                    vo.setLeaveStartTime(leave.getStartTime());
                    vo.setLeaveEndTime(leave.getEndTime());
                } else {
                    vo.setLeaveTypeText("请假");
                }
            } else if (record.getCheckInTime() != null) {
                vo.setTimeLabel(record.getCheckInTime().format(TIME_LABEL_FORMATTER));
            } else if (studentStatus == StudentStatus.CHECKED_OUT && record.getCheckOutTime() != null) {
                vo.setTimeLabel(record.getCheckOutTime().format(TIME_LABEL_FORMATTER));
            }
            history.add(vo);
        }
        return history;
    }

    @Override
    public int countMonthAttendanceDays(Long studentId, YearMonth month) {
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();
        return (int) attendanceRecordService.count(new LambdaQueryWrapper<AttendanceRecord>()
                .eq(AttendanceRecord::getStudentId, studentId)
                .between(AttendanceRecord::getAttendanceDate, start, end)
                .in(AttendanceRecord::getStatus,
                        AttendanceStatus.CHECKED_IN.getCode(),
                        AttendanceStatus.CHECKED_OUT.getCode()));
    }

    @Override
    public int countTotalAttendanceDays(Long studentId) {
        return (int) attendanceRecordService.count(new LambdaQueryWrapper<AttendanceRecord>()
                .eq(AttendanceRecord::getStudentId, studentId)
                .in(AttendanceRecord::getStatus,
                        AttendanceStatus.CHECKED_IN.getCode(),
                        AttendanceStatus.CHECKED_OUT.getCode()));
    }

    private boolean isLeaveStatus(StudentStatus studentStatus) {
        return studentStatus == StudentStatus.ON_LEAVE || studentStatus == StudentStatus.LEAVE_PENDING;
    }

    private LeaveRequest resolveLeaveForRecord(AttendanceRecord record, LeaveRequest pendingLeave) {
        if (record.getLeaveRequestId() != null) {
            LeaveRequest linked = leaveRequestService.getById(record.getLeaveRequestId());
            if (linked != null) {
                return linked;
            }
        }
        return pendingLeave;
    }

    private String resolveLeaveTypeText(Integer leaveType) {
        if (Objects.equals(leaveType, LeaveType.PERSONAL.getCode())) {
            return LeaveType.PERSONAL.getDesc();
        }
        if (Objects.equals(leaveType, LeaveType.SICK.getCode())) {
            return LeaveType.SICK.getDesc();
        }
        if (Objects.equals(leaveType, LeaveType.OTHER.getCode())) {
            return LeaveType.OTHER.getDesc();
        }
        return "请假";
    }

    private String resolveHistoryStatusText(StudentProfile student, AttendanceRecord record, StudentStatus studentStatus) {
        if (studentStatus == StudentStatus.CHECKED_IN || studentStatus == StudentStatus.OVERTIME) {
            if (isLateCheckIn(student.getClassId(), record)) {
                return "迟到";
            }
            return "正常";
        }
        return studentStatus.getDesc();
    }

    private boolean isLateCheckIn(Long classId, AttendanceRecord record) {
        if (record.getCheckInTime() == null || classId == null || record.getAttendanceDate() == null) {
            return false;
        }
        OrgClassSchedule schedule = hostingClassScheduleService.getSchedule(classId, record.getAttendanceDate());
        if (schedule == null || schedule.getClassStartTime() == null) {
            return false;
        }
        LocalDateTime start = LocalDateTime.of(record.getAttendanceDate(), schedule.getClassStartTime());
        return record.getCheckInTime().isAfter(start);
    }
}
