package com.sqx.app.hosting.attendance.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sqx.app.hosting.attendance.service.TeacherAttendanceService;
import com.sqx.app.hosting.common.service.HostingAttendanceBizService;
import com.sqx.app.hosting.common.service.HostingAttendanceEventService;
import com.sqx.app.hosting.common.service.HostingStudentStatusService;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.bo.*;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.domain.vo.AttendanceVo;
import com.sqx.app.hosting.domain.vo.TeacherAttendanceItemVo;
import com.sqx.app.hosting.domain.vo.TeacherAttendanceListVo;
import com.sqx.app.hosting.enums.*;
import com.sqx.app.hosting.message.service.HostingNotificationService;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.app.hosting.utils.StudentStatusHelper;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.mybatis.utils.PageUtil;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Teacher Attendance Service 服务实现。
 */
@Service
public class TeacherAttendanceServiceImpl implements TeacherAttendanceService {

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private IAttendanceRecordService iAttendanceRecordService;
    @Resource
    private IStudentProfileService iStudentProfileService;
    @Resource
    private ITeacherProfileService iTeacherProfileService;
    @Resource
    private IStudentClassRelationService iStudentClassRelationService;
    @Resource
    private IOrgClassService iOrgClassService;
    @Resource
    private ILeaveRequestService iLeaveRequestService;
    @Resource
    private HostingStudentStatusService hostingStudentStatusService;
    @Resource
    private HostingAttendanceBizService hostingAttendanceBizService;
    @Resource
    private HostingAttendanceEventService hostingAttendanceEventService;
    @Resource
    private HostingNotificationService hostingNotificationService;
    @Resource
    private IStudentParentRelationService iStudentParentRelationService;

    @Override
    public TeacherAttendanceListVo classList(ClassDatePageBo bo) {
        hostingContextHelper.requireTeacher();
        Long classId = hostingContextHelper.resolveTeacherClassId(bo.getClassId());
        LocalDate date = Objects.nonNull(bo.getAttendanceDate()) ? bo.getAttendanceDate() : LocalDate.now();

        TeacherAttendanceListVo result = new TeacherAttendanceListVo();
        result.setClassId(classId);
        OrgClass clazz = iOrgClassService.getById(classId);
        if (clazz != null) {
            result.setClassName(clazz.getName());
        }

        List<Long> studentIds = getClassStudentIds(classId);
        List<TeacherAttendanceItemVo> items = new ArrayList<>();
        int totalCount = 0;
        int checkedIn = 0;
        int absent = 0;
        int leave = 0;

        for (Long studentId : studentIds) {
            StudentProfile student = iStudentProfileService.getById(studentId);
            if (student == null) {
                continue;
            }
            if (StringUtils.isNotBlank(bo.getKeyword()) && !StringUtils.contains(student.getName(), bo.getKeyword().trim())) {
                continue;
            }
            AttendanceRecord attendance = hostingStudentStatusService.getTodayAttendance(studentId, date);
            LeaveRequest pendingLeave = hostingStudentStatusService.getPendingLeave(studentId, date);
            StudentStatus studentStatus = hostingStudentStatusService.resolve(student, date, attendance, pendingLeave);

            totalCount++;
            if (studentStatus == StudentStatus.CHECKED_IN || studentStatus == StudentStatus.OVERTIME) {
                checkedIn++;
            } else if (studentStatus == StudentStatus.ABSENT) {
                absent++;
            } else if (studentStatus == StudentStatus.ON_LEAVE || studentStatus == StudentStatus.LEAVE_PENDING) {
                leave++;
            }

            if (bo.getStudentStatus() != null && !matchFilter(bo.getStudentStatus(), studentStatus)) {
                continue;
            }

            TeacherAttendanceItemVo item = buildItem(student, attendance, pendingLeave, studentStatus, date);
            items.add(item);
        }

        result.setTotalCount(totalCount);
        result.setCheckedInCount(checkedIn);
        result.setAbsentCount(absent);
        result.setLeaveCount(leave);
        Page<TeacherAttendanceItemVo> page = PageUtil.initPage(bo.getPage(), bo.getLimit());
        result.setItems(PageUtil.manualPage(page, items));
        return result;
    }

    @Override
    public IPage<AttendanceVo> list(ClassDatePageBo bo) {
        hostingContextHelper.requireTeacher();
        Long classId = hostingContextHelper.resolveTeacherClassId(bo.getClassId());
        Page<AttendanceRecord> page = PageUtil.initPage(bo.getPage(), bo.getLimit());
        QueryWrapper<AttendanceRecord> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(AttendanceRecord::getClassId, classId)
                .eq(AttendanceRecord::getAttendanceDate,
                        Objects.nonNull(bo.getAttendanceDate()) ? bo.getAttendanceDate() : LocalDate.now())
                .orderByDesc(AttendanceRecord::getAttendanceDate);
        if (StringUtils.isNotBlank(bo.getKeyword())) {
            List<Long> studentIds = searchStudentIds(bo.getKeyword());
            if (CollectionUtils.isEmpty(studentIds)) {
                return PageUtil.copyPage(page, new ArrayList<>());
            }
            qw.lambda().in(AttendanceRecord::getStudentId, studentIds);
        }
        IPage<AttendanceRecord> iPage = iAttendanceRecordService.page(page, qw);
        List<AttendanceVo> voList = iPage.getRecords().stream().map(this::toVo).collect(Collectors.toList());
        return PageUtil.copyPage(iPage, voList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sign(AttendanceSignBo bo) {
        hostingContextHelper.requireTeacher();
        hostingContextHelper.validateTeacherClassAccess(bo.getClassId());
        Long teacherId = hostingContextHelper.getCurrentUserId();
        LocalDate date = Objects.nonNull(bo.getAttendanceDate()) ? bo.getAttendanceDate() : LocalDate.now();

        StudentProfile student = iStudentProfileService.getById(bo.getStudentId());
        if (student == null) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }
        if (hostingStudentStatusService.hasUnpaidBill(student.getId())) {
            throw new BizException("学员存在待缴费用，暂不可签到");
        }
        if (!hostingStudentStatusService.hasActiveContract(student.getId())) {
            throw new BizException("学员未缴费或未入托，暂不可签到");
        }

        Integer status = bo.getStatus() == null ? AttendanceStatus.CHECKED_IN.getCode() : bo.getStatus();
        if (AttendanceStatus.CHECKED_IN.getCode().equals(status)) {
            hostingAttendanceBizService.checkIn(student, bo.getClassId(), teacherId, date);
            return;
        }

        QueryWrapper<AttendanceRecord> existQw = new QueryWrapper<>();
        existQw.lambda()
                .eq(AttendanceRecord::getStudentId, bo.getStudentId())
                .eq(AttendanceRecord::getAttendanceDate, date);
        if (iAttendanceRecordService.count(existQw) > 0) {
            throw new BizException(HostingError.ATTENDANCE_EXISTS);
        }
        AttendanceRecord record = new AttendanceRecord();
        record.setStudentId(bo.getStudentId());
        record.setClassId(bo.getClassId());
        record.setAttendanceDate(date);
        record.setStatus(status);
        record.setTemperature(bo.getTemperature());
        record.setHealthNote(bo.getHealthNote());
        record.setRemark(bo.getRemark());
        record.setConfirmTeacherId(teacherId);
        if (AttendanceStatus.CHECKED_OUT.getCode().equals(status)) {
            record.setCheckOutTime(LocalDateTime.now());
        }
        iAttendanceRecordService.save(record);
    }

    @Override
    public void batchSign(AttendanceBatchSignBo bo) {
        hostingContextHelper.requireTeacher();
        hostingContextHelper.validateTeacherClassAccess(bo.getClassId());
        LocalDate date = Objects.nonNull(bo.getAttendanceDate()) ? bo.getAttendanceDate() : LocalDate.now();
        Integer status = bo.getStatus() == null ? AttendanceStatus.CHECKED_IN.getCode() : bo.getStatus();
        for (Long studentId : bo.getStudentIds()) {
            try {
                AttendanceSignBo signBo = new AttendanceSignBo();
                signBo.setStudentId(studentId);
                signBo.setClassId(bo.getClassId());
                signBo.setAttendanceDate(date);
                signBo.setStatus(status);
                sign(signBo);
            } catch (BizException ignored) {
                // 跳过已签到或不可签到学员
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void registerLeave(TeacherRegisterLeaveBo bo) {
        hostingContextHelper.requireTeacher();
        hostingContextHelper.validateTeacherClassAccess(bo.getClassId());
        Long teacherId = hostingContextHelper.getCurrentUserId();
        LocalDate date = bo.getLeaveDate() == null ? LocalDate.now() : bo.getLeaveDate();

        StudentProfile student = iStudentProfileService.getById(bo.getStudentId());
        if (student == null) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }

        LeaveRequest request = new LeaveRequest();
        request.setStudentId(bo.getStudentId());
        request.setParentUserId(0L);
        request.setLeaveType(bo.getLeaveType());
        request.setStartTime(date.atStartOfDay());
        request.setEndTime(date.atTime(23, 59, 59));
        request.setReason(StringUtils.defaultIfBlank(bo.getReason(), "教师登记请假"));
        request.setStatus(LeaveStatus.APPROVED.getCode());
        request.setApproveTeacherId(teacherId);
        request.setApproveTime(LocalDateTime.now());
        request.setApproveRemark("教师登记");
        iLeaveRequestService.save(request);

        hostingAttendanceBizService.markLeave(student, bo.getClassId(), teacherId, date, request.getId(), bo.getLeaveType());
        hostingAttendanceEventService.record(student.getId(), bo.getClassId(), date, AttendanceEventType.TEACHER_LEAVE,
                "教师登记请假", request.getReason(), "leave", request.getId(), teacherId, HostingRoleType.TEACHER);

        notifyParents(student.getId(), MessageType.LEAVE.getCode(), "请假登记",
                "老师已为学员登记请假：" + request.getReason(), "leave", request.getId());
    }

    @Override
    public AttendanceVo detail(AttendanceDetailBo bo) {
        hostingContextHelper.requireTeacher();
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
        return toDetailVo(student, record, bo.getAttendanceDate());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(AttendanceSaveBo bo) {
        hostingContextHelper.requireTeacher();
        if (Objects.nonNull(bo.getClassId())) {
            hostingContextHelper.validateTeacherClassAccess(bo.getClassId());
        }
        Long teacherId = hostingContextHelper.getCurrentUserId();
        StudentProfile student = iStudentProfileService.getById(bo.getStudentId());
        if (student == null) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }
        Long classId = bo.getClassId() == null ? student.getClassId() : bo.getClassId();
        if (classId == null) {
            throw new BizException("学员未绑定班级，无法保存考勤");
        }

        StudentStatus targetStatus = StudentStatusHelper.fromCode(bo.getStudentStatus());
        if (targetStatus == null) {
            throw new BizException("学员状态不能为空");
        }
        if (!StudentStatusHelper.isSaveable(targetStatus)) {
            throw new BizException("当前学员状态不支持保存考勤");
        }

        AttendanceRecord record;
        switch (targetStatus) {
            case CHECKED_IN:
            case OVERTIME:
                record = hostingAttendanceBizService.checkIn(student, classId, teacherId, bo.getAttendanceDate());
                break;
            case CHECKED_OUT:
                record = hostingAttendanceBizService.checkOut(student, classId, teacherId, bo.getAttendanceDate(),
                        HostingRoleType.TEACHER.getCode(), false);
                break;
            case ABSENT:
                record = hostingAttendanceBizService.markAbsent(student, classId, bo.getAttendanceDate());
                break;
            case ON_LEAVE:
            case LEAVE_PENDING:
                record = saveLeaveRecord(student, classId, teacherId, bo.getAttendanceDate());
                hostingAttendanceEventService.record(student.getId(), classId, bo.getAttendanceDate(),
                        AttendanceEventType.TEACHER_LEAVE, "补签请假",
                        StringUtils.defaultIfBlank(bo.getRemark(), "教师补签登记请假"),
                        "attendance", record.getId(), teacherId, HostingRoleType.TEACHER);
                break;
            default:
                record = saveAttendanceRecord(student, classId, teacherId, bo.getAttendanceDate(), targetStatus);
                hostingAttendanceEventService.record(student.getId(), classId, bo.getAttendanceDate(),
                        resolveManualEventType(targetStatus), "补签修改",
                        buildManualEventContent(targetStatus, bo.getRemark()),
                        "attendance", record.getId(), teacherId, HostingRoleType.TEACHER);
                break;
        }

        applyOptionalFields(record, bo, teacherId);
        iAttendanceRecordService.updateById(record);
    }

    private AttendanceRecord saveLeaveRecord(StudentProfile student, Long classId, Long teacherId, LocalDate date) {
        AttendanceRecord record = getOrCreateRecord(student, classId, teacherId, date);
        record.setStatus(AttendanceStatus.LEAVE.getCode());
        iAttendanceRecordService.saveOrUpdate(record);
        return record;
    }

    private AttendanceRecord saveAttendanceRecord(StudentProfile student, Long classId, Long teacherId,
                                                    LocalDate date, StudentStatus targetStatus) {
        AttendanceRecord record = getOrCreateRecord(student, classId, teacherId, date);
        Integer attendanceStatus = StudentStatusHelper.toAttendanceStatus(targetStatus);
        if (attendanceStatus == null) {
            throw new BizException("当前学员状态无法转换为考勤记录");
        }
        record.setStatus(attendanceStatus);
        if (AttendanceStatus.CHECKED_IN.getCode().equals(attendanceStatus) && record.getCheckInTime() == null) {
            record.setCheckInTime(LocalDateTime.now());
        }
        if (AttendanceStatus.CHECKED_OUT.getCode().equals(attendanceStatus) && record.getCheckOutTime() == null) {
            record.setCheckOutTime(LocalDateTime.now());
        }
        iAttendanceRecordService.saveOrUpdate(record);
        return record;
    }

    private AttendanceRecord getOrCreateRecord(StudentProfile student, Long classId, Long teacherId, LocalDate date) {
        QueryWrapper<AttendanceRecord> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(AttendanceRecord::getStudentId, student.getId())
                .eq(AttendanceRecord::getAttendanceDate, date)
                .last("limit 1");
        AttendanceRecord record = iAttendanceRecordService.getOne(qw);
        if (record == null) {
            record = new AttendanceRecord();
            record.setStudentId(student.getId());
            record.setClassId(classId);
            record.setAttendanceDate(date);
            record.setConfirmTeacherId(teacherId);
        }
        return record;
    }

    private void applyOptionalFields(AttendanceRecord record, AttendanceSaveBo bo, Long teacherId) {
        if (Objects.nonNull(bo.getClassId())) {
            record.setClassId(bo.getClassId());
        }
        if (StringUtils.isNotBlank(bo.getTemperature())) {
            record.setTemperature(new java.math.BigDecimal(bo.getTemperature()));
        }
        if (StringUtils.isNotBlank(bo.getHealthNote())) {
            record.setHealthNote(bo.getHealthNote());
        }
        if (StringUtils.isNotBlank(bo.getRemark())) {
            record.setRemark(bo.getRemark());
        }
        record.setConfirmTeacherId(teacherId);
    }

    private AttendanceEventType resolveManualEventType(StudentStatus targetStatus) {
        if (targetStatus == StudentStatus.ABSENT) {
            return AttendanceEventType.ABSENT;
        }
        if (targetStatus == StudentStatus.CHECKED_OUT) {
            return AttendanceEventType.CHECK_OUT;
        }
        return AttendanceEventType.CHECK_IN;
    }

    private String buildManualEventContent(StudentStatus targetStatus, String remark) {
        String content = "状态调整为" + targetStatus.getDesc();
        if (StringUtils.isNotBlank(remark)) {
            content += "，备注：" + remark.trim();
        }
        return content;
    }

    private AttendanceVo toDetailVo(StudentProfile student, AttendanceRecord record, LocalDate attendanceDate) {
        AttendanceVo vo = new AttendanceVo();
        vo.setStudentId(student.getId());
        vo.setStudentName(student.getName());
        vo.setClassId(student.getClassId());
        vo.setAttendanceDate(attendanceDate);
        if (record != null) {
            BeanUtils.copyProperties(record, vo);
            if (Objects.nonNull(record.getConfirmTeacherId())) {
                QueryWrapper<TeacherProfile> tqw = new QueryWrapper<>();
                tqw.lambda().eq(TeacherProfile::getUserId, record.getConfirmTeacherId()).last("limit 1");
                TeacherProfile teacher = iTeacherProfileService.getOne(tqw);
                if (Objects.nonNull(teacher)) {
                    vo.setConfirmTeacherName(teacher.getName());
                }
            }
        }
        LeaveRequest pendingLeave = hostingStudentStatusService.getPendingLeave(student.getId(), attendanceDate);
        StudentStatus studentStatus = hostingStudentStatusService.resolve(student, attendanceDate, record, pendingLeave);
        vo.setStudentStatus(studentStatus.getCode());
        vo.setStudentStatusText(studentStatus.getDesc());
        vo.setHistoryRecords(hostingAttendanceEventService.listHistory(student.getId(), 10, attendanceDate));
        return vo;
    }

    private TeacherAttendanceItemVo buildItem(StudentProfile student, AttendanceRecord attendance,
                                              LeaveRequest pendingLeave, StudentStatus studentStatus,
                                              LocalDate date) {
        TeacherAttendanceItemVo item = new TeacherAttendanceItemVo();
        item.setStudentId(student.getId());
        item.setStudentName(student.getName());
        item.setStudentNo(student.getStudentNo());
        item.setAvatar(student.getAvatar());
        item.setStudentStatus(studentStatus.getCode());
        item.setStudentStatusText(studentStatus.getDesc());
        if (attendance != null) {
            item.setAttendanceId(attendance.getId());
            item.setCheckInTime(attendance.getCheckInTime());
            item.setCheckOutTime(attendance.getCheckOutTime());
            item.setOvertimeMinutes(attendance.getOvertimeMinutes());
        }
        if (pendingLeave != null) {
            item.setLeaveId(pendingLeave.getId());
            item.setLeaveType(pendingLeave.getLeaveType());
        }
        item.setTotalAttendanceDays(hostingAttendanceEventService.countTotalAttendanceDays(student.getId()));
        return item;
    }

    private boolean matchFilter(Integer filterStatus, StudentStatus studentStatus) {
        if (filterStatus == null) {
            return true;
        }
        if (StudentStatus.CHECKED_IN.getCode().equals(filterStatus)) {
            return studentStatus == StudentStatus.CHECKED_IN || studentStatus == StudentStatus.OVERTIME;
        }
        if (StudentStatus.ON_LEAVE.getCode().equals(filterStatus)) {
            return studentStatus == StudentStatus.ON_LEAVE || studentStatus == StudentStatus.LEAVE_PENDING;
        }
        return filterStatus.equals(studentStatus.getCode());
    }

    private List<Long> getClassStudentIds(Long classId) {
        QueryWrapper<StudentClassRelation> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(StudentClassRelation::getClassId, classId)
                .eq(StudentClassRelation::getStatus, 1);
        return iStudentClassRelationService.list(qw).stream()
                .map(StudentClassRelation::getStudentId)
                .distinct()
                .collect(Collectors.toList());
    }

    private void notifyParents(Long studentId, String msgType, String title, String content, String bizType, Long bizId) {
        QueryWrapper<StudentParentRelation> qw = new QueryWrapper<>();
        qw.lambda().eq(StudentParentRelation::getStudentId, studentId);
        for (StudentParentRelation relation : iStudentParentRelationService.list(qw)) {
            hostingNotificationService.send(relation.getParentUserId(), studentId, HostingRoleType.PARENT.getCode(),
                    msgType, title, content, bizType, bizId, "/pages/message/index");
        }
    }

    private List<Long> searchStudentIds(String keyword) {
        QueryWrapper<StudentProfile> qw = new QueryWrapper<>();
        qw.lambda().like(StudentProfile::getName, keyword);
        return iStudentProfileService.list(qw).stream()
                .map(StudentProfile::getId)
                .collect(Collectors.toList());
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
