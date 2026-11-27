package com.sqx.app.hosting.leave.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sqx.app.hosting.common.service.HostingAttendanceBizService;
import com.sqx.app.hosting.common.service.HostingAttendanceEventService;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.bo.LeaveApproveBo;
import com.sqx.app.hosting.domain.bo.LeavePageBo;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.domain.vo.LeaveVo;
import com.sqx.app.hosting.enums.*;
import com.sqx.app.hosting.leave.service.TeacherLeaveService;
import com.sqx.app.hosting.message.service.HostingNotificationService;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.mybatis.utils.PageUtil;
import org.apache.commons.collections4.CollectionUtils;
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
 * Teacher Leave Service 服务实现。
 */
@Service
public class TeacherLeaveServiceImpl implements TeacherLeaveService {

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private ILeaveRequestService iLeaveRequestService;
    @Resource
    private IStudentProfileService iStudentProfileService;
    @Resource
    private ILeaveApprovalLogService iLeaveApprovalLogService;
    @Resource
    private HostingNotificationService hostingNotificationService;
    @Resource
    private IStudentClassRelationService iStudentClassRelationService;
    @Resource
    private IOrgClassService orgClassService;
    @Resource
    private HostingAttendanceBizService hostingAttendanceBizService;
    @Resource
    private HostingAttendanceEventService hostingAttendanceEventService;

    @Override
    public IPage<LeaveVo> list(LeavePageBo bo) {
        hostingContextHelper.requireTeacher();
        List<Long> studentIds = getAccessibleStudentIds(bo.getClassId());
        if (CollectionUtils.isEmpty(studentIds)) {
            Page<LeaveRequest> emptyPage = PageUtil.initPage(bo.getPage(), bo.getLimit());
            return PageUtil.copyPage(emptyPage, new ArrayList<>());
        }

        Page<LeaveRequest> page = PageUtil.initPage(bo.getPage(), bo.getLimit());
        QueryWrapper<LeaveRequest> qw = new QueryWrapper<>();
        qw.lambda()
                .in(LeaveRequest::getStudentId, studentIds)
                .eq(Objects.nonNull(bo.getStatus()), LeaveRequest::getStatus, bo.getStatus())
                .orderByDesc(LeaveRequest::getCreateTime);
        IPage<LeaveRequest> iPage = iLeaveRequestService.page(page, qw);
        List<LeaveVo> voList = iPage.getRecords().stream().map(this::toVo).collect(Collectors.toList());
        return PageUtil.copyPage(iPage, voList);
    }

    @Override
    public LeaveVo detail(Long leaveId) {
        hostingContextHelper.requireTeacher();
        LeaveRequest request = iLeaveRequestService.getById(leaveId);
        if (request == null) {
            throw new BizException(HostingError.LEAVE_NOT_FOUND);
        }
        StudentProfile student = iStudentProfileService.getById(request.getStudentId());
        if (student != null && student.getClassId() != null) {
            hostingContextHelper.validateTeacherClassAccess(student.getClassId());
        }
        return toVo(request);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(LeaveApproveBo bo) {
        hostingContextHelper.requireTeacher();
        Long teacherId = hostingContextHelper.getCurrentUserId();

        LeaveRequest request = iLeaveRequestService.getById(bo.getLeaveId());
        if (Objects.isNull(request)) {
            throw new BizException(HostingError.LEAVE_NOT_FOUND);
        }
        if (!LeaveStatus.PENDING.getCode().equals(request.getStatus())) {
            throw new BizException(HostingError.LEAVE_ALREADY_APPROVED);
        }

        StudentProfile student = iStudentProfileService.getById(request.getStudentId());
        if (Objects.nonNull(student) && Objects.nonNull(student.getClassId())) {
            hostingContextHelper.validateTeacherClassAccess(student.getClassId());
        }

        boolean approved = Boolean.TRUE.equals(bo.getApproved());
        request.setApproveTeacherId(teacherId);
        request.setApproveRemark(bo.getApproveRemark());
        request.setApproveTime(LocalDateTime.now());
        request.setStatus(approved ? LeaveStatus.APPROVED.getCode() : LeaveStatus.REJECTED.getCode());
        iLeaveRequestService.updateById(request);

        LeaveApprovalLog log = new LeaveApprovalLog();
        log.setLeaveId(request.getId());
        log.setOperatorId(teacherId);
        log.setAction(approved ? 1 : 2);
        log.setRemark(bo.getApproveRemark());
        iLeaveApprovalLogService.save(log);

        String studentName = student == null ? "学员" : student.getName();
        if (approved && student != null && student.getClassId() != null) {
            LocalDate date = request.getStartTime().toLocalDate();
            hostingAttendanceBizService.markLeave(student, student.getClassId(), teacherId, date,
                    request.getId(), request.getLeaveType());
            hostingAttendanceEventService.record(student.getId(), student.getClassId(), date,
                    AttendanceEventType.LEAVE_APPROVE, "请假审批通过",
                    studentName + " 的请假申请已通过", "leave", request.getId(),
                    teacherId, HostingRoleType.TEACHER);
        } else if (!approved) {
            hostingAttendanceEventService.record(request.getStudentId(),
                    student == null ? null : student.getClassId(),
                    request.getStartTime().toLocalDate(), AttendanceEventType.LEAVE_REJECT,
                    "请假审批拒绝", studentName + " 的请假申请已被拒绝", "leave", request.getId(),
                    teacherId, HostingRoleType.TEACHER);
        }

        String title = approved ? "请假审批通过" : "请假审批拒绝";
        String content = approved
                ? studentName + " 的请假申请已通过"
                : studentName + " 的请假申请已被拒绝";
        hostingNotificationService.send(request.getParentUserId(), request.getStudentId(),
                HostingRoleType.PARENT.getCode(), MessageType.LEAVE.getCode(), title, content,
                "leave", request.getId(), "/pages/message/index");
    }

    private List<Long> getAccessibleStudentIds(Long classId) {
        Long resolvedClassId = hostingContextHelper.resolveTeacherClassId(classId);
        QueryWrapper<StudentClassRelation> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(StudentClassRelation::getClassId, resolvedClassId)
                .eq(StudentClassRelation::getStatus, 1);
        return iStudentClassRelationService.list(qw).stream()
                .map(StudentClassRelation::getStudentId)
                .distinct()
                .collect(Collectors.toList());
    }

    private LeaveVo toVo(LeaveRequest request) {
        LeaveVo vo = new LeaveVo();
        BeanUtils.copyProperties(request, vo);
        StudentProfile student = iStudentProfileService.getById(request.getStudentId());
        if (Objects.nonNull(student)) {
            vo.setStudentName(student.getName());
            vo.setStudentNo(student.getStudentNo());
            vo.setAvatar(student.getAvatar());
            if (student.getClassId() != null) {
                OrgClass clazz = orgClassService.getById(student.getClassId());
                if (clazz != null) {
                    vo.setClassName(clazz.getName());
                }
            }
        }
        return vo;
    }
}
