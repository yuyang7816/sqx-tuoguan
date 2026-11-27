package com.sqx.app.hosting.leave.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sqx.app.hosting.db.service.ILeaveRequestService;
import com.sqx.app.hosting.db.service.IOrgClassService;
import com.sqx.app.hosting.db.service.IStudentProfileService;
import com.sqx.app.hosting.domain.bo.LeaveApplyBo;
import com.sqx.app.hosting.domain.bo.ParentLeavePageBo;
import com.sqx.app.hosting.domain.entity.OrgClass;
import com.sqx.app.hosting.domain.entity.StudentProfile;
import com.sqx.app.hosting.domain.entity.LeaveRequest;
import com.sqx.app.hosting.domain.vo.LeaveVo;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.common.service.HostingAttendanceEventService;
import com.sqx.app.hosting.common.service.HostingStudentStatusService;
import com.sqx.app.hosting.enums.AttendanceEventType;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.app.hosting.enums.LeaveStatus;
import com.sqx.app.hosting.enums.MessageType;
import com.sqx.app.hosting.leave.service.ParentLeaveService;
import com.sqx.app.hosting.message.service.HostingNotificationService;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.mybatis.utils.PageUtil;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;


/**
 * Parent Leave Service 服务实现。
 */
@Service
public class ParentLeaveServiceImpl implements ParentLeaveService {

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private ILeaveRequestService iLeaveRequestService;
    @Resource
    private HostingNotificationService hostingNotificationService;
    @Resource
    private HostingAttendanceEventService hostingAttendanceEventService;
    @Resource
    private IStudentProfileService iStudentProfileService;
    @Resource
    private IOrgClassService iOrgClassService;
    @Resource
    private HostingStudentStatusService hostingStudentStatusService;

    @Override
    public IPage<LeaveVo> list(ParentLeavePageBo bo) {
        hostingContextHelper.requireParent();
        Long userId = hostingContextHelper.getCurrentUserId();
        List<Long> studentIds = hostingContextHelper.getParentStudentIds();
        if (studentIds.isEmpty()) {
            Page<LeaveRequest> emptyPage = PageUtil.initPage(bo.getPage(), bo.getLimit());
            return PageUtil.copyPage(emptyPage, new ArrayList<>());
        }
        if (bo.getStudentId() != null) {
            hostingContextHelper.validateParentStudentAccess(bo.getStudentId());
            studentIds = studentIds.stream()
                    .filter(id -> Objects.equals(id, bo.getStudentId()))
                    .collect(Collectors.toList());
        }
        Page<LeaveRequest> page = PageUtil.initPage(bo.getPage(), bo.getLimit());
        QueryWrapper<LeaveRequest> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(LeaveRequest::getParentUserId, userId)
                .in(LeaveRequest::getStudentId, studentIds)
                .eq(Objects.nonNull(bo.getStatus()), LeaveRequest::getStatus, bo.getStatus())
                .orderByDesc(LeaveRequest::getCreateTime);
        IPage<LeaveRequest> iPage = iLeaveRequestService.page(page, qw);
        List<LeaveVo> voList = iPage.getRecords().stream().map(this::toVo).collect(Collectors.toList());
        return PageUtil.copyPage(iPage, voList);
    }

    @Override
    public LeaveVo detail(Long leaveId) {
        hostingContextHelper.requireParent();
        Long userId = hostingContextHelper.getCurrentUserId();
        LeaveRequest request = iLeaveRequestService.getById(leaveId);
        if (request == null) {
            throw new BizException(HostingError.LEAVE_NOT_FOUND);
        }
        if (!Objects.equals(request.getParentUserId(), userId)) {
            throw new BizException(HostingError.ACCESS_DENIED);
        }
        hostingContextHelper.validateParentStudentAccess(request.getStudentId());
        return toVo(request);
    }

    private LeaveVo toVo(LeaveRequest request) {
        LeaveVo vo = new LeaveVo();
        BeanUtils.copyProperties(request, vo);
        StudentProfile student = iStudentProfileService.getById(request.getStudentId());
        if (student != null) {
            vo.setStudentName(student.getName());
            vo.setStudentNo(student.getStudentNo());
            vo.setAvatar(student.getAvatar());
            if (student.getClassId() != null) {
                OrgClass clazz = iOrgClassService.getById(student.getClassId());
                if (clazz != null) {
                    vo.setClassName(clazz.getName());
                }
            }
        }
        return vo;
    }

    /**
     * apply
     */
    public void apply(LeaveApplyBo bo) {
        hostingContextHelper.requireParent();
        hostingContextHelper.validateParentStudentAccess(bo.getStudentId());
        if (!bo.getEndTime().isAfter(bo.getStartTime())) {
            throw new BizException(HostingError.LEAVE_TIME_INVALID);
        }
        validateNoOverlappingLeave(bo.getStudentId(), bo.getStartTime(), bo.getEndTime());
        hostingStudentStatusService.validateLeaveWithinContract(
                bo.getStudentId(), bo.getStartTime(), bo.getEndTime());
        Long userId = hostingContextHelper.getCurrentUserId();
        LeaveRequest request = new LeaveRequest();
        request.setStudentId(bo.getStudentId());
        request.setParentUserId(userId);
        request.setLeaveType(bo.getLeaveType());
        request.setStartTime(bo.getStartTime());
        request.setEndTime(bo.getEndTime());
        request.setReason(bo.getReason());
        request.setAttachmentUrls(bo.getAttachmentUrls());
        request.setStatus(LeaveStatus.PENDING.getCode());
        iLeaveRequestService.save(request);

        StudentProfile student = iStudentProfileService.getById(bo.getStudentId());
        String studentName = student == null ? "学员" : student.getName();
        hostingAttendanceEventService.record(bo.getStudentId(),
                student == null ? null : student.getClassId(),
                bo.getStartTime().toLocalDate(), AttendanceEventType.LEAVE_APPLY,
                "请假申请已提交", studentName + " 提交了请假申请", "leave", request.getId(),
                userId, HostingRoleType.PARENT);
        hostingNotificationService.notifyTeachersByStudent(bo.getStudentId(),
                MessageType.LEAVE.getCode(), "新的请假申请",
                studentName + " 提交了请假申请，请及时审批", "leave", request.getId(),
                "/packageWork/pages/leave/list");
    }

    /**
     * 同一学员在重叠时间段内仅允许一条有效请假（待审批/已通过）。
     */
    private void validateNoOverlappingLeave(Long studentId, LocalDateTime startTime, LocalDateTime endTime) {
        long overlapCount = iLeaveRequestService.count(new LambdaQueryWrapper<LeaveRequest>()
                .eq(LeaveRequest::getStudentId, studentId)
                .in(LeaveRequest::getStatus, LeaveStatus.PENDING.getCode(), LeaveStatus.APPROVED.getCode())
                .le(LeaveRequest::getStartTime, endTime)
                .ge(LeaveRequest::getEndTime, startTime));
        if (overlapCount > 0) {
            throw new BizException("该时间段已有请假申请，请勿重复提交");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long leaveId) {
        hostingContextHelper.requireParent();
        Long userId = hostingContextHelper.getCurrentUserId();
        LeaveRequest request = iLeaveRequestService.getById(leaveId);
        if (request == null) {
            throw new BizException(HostingError.LEAVE_NOT_FOUND);
        }
        if (!Objects.equals(request.getParentUserId(), userId)) {
            throw new BizException(HostingError.ACCESS_DENIED);
        }
        if (!LeaveStatus.PENDING.getCode().equals(request.getStatus())) {
            throw new BizException("仅待审批的请假可撤销");
        }
        request.setStatus(LeaveStatus.CANCELLED.getCode());
        iLeaveRequestService.updateById(request);

        StudentProfile student = iStudentProfileService.getById(request.getStudentId());
        String studentName = student == null ? "学员" : student.getName();
        hostingAttendanceEventService.record(request.getStudentId(),
                student == null ? null : student.getClassId(),
                request.getStartTime().toLocalDate(), AttendanceEventType.LEAVE_REJECT,
                "请假已撤销", studentName + " 的请假申请已撤销", "leave", request.getId(),
                userId, HostingRoleType.PARENT);
        hostingNotificationService.notifyTeachersByStudent(request.getStudentId(),
                MessageType.LEAVE.getCode(), "请假已撤销",
                studentName + " 的家长已撤销请假申请", "leave", request.getId(),
                "/packageWork/pages/leave/list");
    }
}
