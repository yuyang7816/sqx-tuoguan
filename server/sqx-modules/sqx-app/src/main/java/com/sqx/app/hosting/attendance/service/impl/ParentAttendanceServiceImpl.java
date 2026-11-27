package com.sqx.app.hosting.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.sqx.app.hosting.attendance.service.ParentAttendanceService;
import com.sqx.app.hosting.common.service.HostingAttendanceEventService;
import com.sqx.app.hosting.common.service.HostingStudentStatusService;
import com.sqx.app.hosting.db.service.IAttendanceRecordService;
import com.sqx.app.hosting.db.service.IStudentProfileService;
import com.sqx.app.hosting.db.service.ITeacherProfileService;
import com.sqx.app.hosting.domain.bo.AttendanceDetailBo;
import com.sqx.app.hosting.domain.bo.AttendanceMonthBo;
import com.sqx.app.hosting.domain.entity.AttendanceRecord;
import com.sqx.app.hosting.domain.entity.LeaveRequest;
import com.sqx.app.hosting.domain.entity.StudentProfile;
import com.sqx.app.hosting.domain.entity.TeacherProfile;
import com.sqx.app.hosting.domain.vo.AttendanceCalendarDayVo;
import com.sqx.app.hosting.domain.vo.AttendanceVo;
import com.sqx.app.hosting.domain.vo.ParentAttendanceSummaryVo;
import com.sqx.app.hosting.enums.AttendanceStatus;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.enums.StudentStatus;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.common.core.exception.BizException;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Parent Attendance Service 服务实现。
 */
@Service
public class ParentAttendanceServiceImpl implements ParentAttendanceService {

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private IAttendanceRecordService iAttendanceRecordService;
    @Resource
    private IStudentProfileService iStudentProfileService;
    @Resource
    private ITeacherProfileService iTeacherProfileService;
    @Resource
    private HostingStudentStatusService hostingStudentStatusService;
    @Resource
    private HostingAttendanceEventService hostingAttendanceEventService;

    @Override
    public List<AttendanceVo> list(AttendanceMonthBo bo) {
        hostingContextHelper.requireParent();
        if (bo == null || bo.getStudentId() == null || bo.getMonth() == null) {
            throw new BizException("学生ID与查询月份不能为空");
        }
        hostingContextHelper.validateParentStudentAccess(bo.getStudentId());

        LocalDate start = bo.getMonth().atDay(1);
        LocalDate end = bo.getMonth().atEndOfMonth();
        QueryWrapper<AttendanceRecord> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(AttendanceRecord::getStudentId, bo.getStudentId())
                .between(AttendanceRecord::getAttendanceDate, start, end)
                .orderByDesc(AttendanceRecord::getAttendanceDate);
        return iAttendanceRecordService.list(qw).stream()
                .map(this::toVo)
                .collect(Collectors.toList());
    }

    @Override
    public AttendanceVo detail(AttendanceDetailBo bo) {
        hostingContextHelper.requireParent();
        hostingContextHelper.validateParentStudentAccess(bo.getStudentId());

        StudentProfile student = iStudentProfileService.getById(bo.getStudentId());
        if (student == null) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }

        QueryWrapper<AttendanceRecord> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(AttendanceRecord::getStudentId, bo.getStudentId())
                .eq(AttendanceRecord::getAttendanceDate, bo.getAttendanceDate())
                .last("limit 1");
        AttendanceRecord record = iAttendanceRecordService.getOne(qw);
        if (Objects.isNull(record)) {
            return toEmptyDetailVo(student, bo.getAttendanceDate());
        }
        return toVo(record);
    }

    private AttendanceVo toEmptyDetailVo(StudentProfile student, LocalDate attendanceDate) {
        AttendanceVo vo = new AttendanceVo();
        vo.setStudentId(student.getId());
        vo.setStudentName(student.getName());
        vo.setClassId(student.getClassId());
        vo.setAttendanceDate(attendanceDate);
        LeaveRequest pendingLeave = hostingStudentStatusService.getPendingLeave(student.getId(), attendanceDate);
        StudentStatus studentStatus = hostingStudentStatusService.resolve(student, attendanceDate, null, pendingLeave);
        vo.setStudentStatus(studentStatus.getCode());
        vo.setStudentStatusText(studentStatus.getDesc());
        return vo;
    }

    @Override
    public ParentAttendanceSummaryVo summary(AttendanceMonthBo bo) {
        hostingContextHelper.requireParent();
        hostingContextHelper.validateParentStudentAccess(bo.getStudentId());

        StudentProfile student = iStudentProfileService.getById(bo.getStudentId());
        if (student == null) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }

        YearMonth month = bo.getMonth();
        LocalDate today = LocalDate.now();
        AttendanceRecord todayRecord = hostingStudentStatusService.getTodayAttendance(student.getId(), today);
        LeaveRequest pendingLeave = hostingStudentStatusService.getPendingLeave(student.getId(), today);
        StudentStatus studentStatus = hostingStudentStatusService.resolve(student, today, todayRecord, pendingLeave);

        ParentAttendanceSummaryVo vo = new ParentAttendanceSummaryVo();
        vo.setStudentId(student.getId());
        vo.setStudentName(student.getName());
        vo.setMonth(month.toString());
        vo.setMonthAttendanceDays(hostingAttendanceEventService.countMonthAttendanceDays(student.getId(), month));
        vo.setTotalAttendanceDays(hostingAttendanceEventService.countTotalAttendanceDays(student.getId()));
        vo.setStudentStatus(studentStatus.getCode());
        vo.setStudentStatusText(studentStatus.getDesc());
        vo.setCalendarDays(buildCalendar(student.getId(), month));
        vo.setTodayEvents(hostingAttendanceEventService.listEvents(student.getId(), today));
        return vo;
    }

    private List<AttendanceCalendarDayVo> buildCalendar(Long studentId, YearMonth month) {
        LocalDate start = month.atDay(1);
        LocalDate end = month.atEndOfMonth();
        QueryWrapper<AttendanceRecord> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(AttendanceRecord::getStudentId, studentId)
                .between(AttendanceRecord::getAttendanceDate, start, end);
        List<AttendanceRecord> records = iAttendanceRecordService.list(qw);
        List<AttendanceCalendarDayVo> days = new ArrayList<>();
        for (AttendanceRecord record : records) {
            AttendanceCalendarDayVo day = new AttendanceCalendarDayVo();
            day.setDate(record.getAttendanceDate());
            day.setStatus(record.getStatus());
            day.setStatusText(AttendanceStatus.values().length > 0
                    ? resolveAttendanceText(record.getStatus()) : "");
            day.setHasEvent(true);
            days.add(day);
        }
        return days;
    }

    private String resolveAttendanceText(Integer status) {
        for (AttendanceStatus item : AttendanceStatus.values()) {
            if (item.getCode().equals(status)) {
                return item.getDesc();
            }
        }
        return "";
    }

    private AttendanceVo toVo(AttendanceRecord record) {
        AttendanceVo vo = new AttendanceVo();
        BeanUtils.copyProperties(record, vo);
        StudentProfile student = iStudentProfileService.getById(record.getStudentId());
        if (Objects.nonNull(student)) {
            vo.setStudentName(student.getName());
        }
        if (Objects.nonNull(record.getConfirmTeacherId())) {
            QueryWrapper<TeacherProfile> tqw = new QueryWrapper<>();
            tqw.lambda().eq(TeacherProfile::getUserId, record.getConfirmTeacherId()).last("limit 1");
            TeacherProfile teacher = iTeacherProfileService.getOne(tqw);
            if (Objects.nonNull(teacher)) {
                vo.setConfirmTeacherName(teacher.getName());
            }
        }
        if (Objects.nonNull(student)) {
            LeaveRequest pendingLeave = hostingStudentStatusService.getPendingLeave(
                    record.getStudentId(), record.getAttendanceDate());
            StudentStatus studentStatus = hostingStudentStatusService.resolve(
                    student, record.getAttendanceDate(), record, pendingLeave);
            vo.setStudentStatus(studentStatus.getCode());
            vo.setStudentStatusText(studentStatus.getDesc());
        }
        return vo;
    }
}
