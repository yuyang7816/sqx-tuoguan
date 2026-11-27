package com.sqx.app.hosting.pickup.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sqx.app.hosting.common.service.HostingClassScheduleService;
import com.sqx.app.hosting.common.service.HostingStudentStatusService;
import com.sqx.app.hosting.common.service.HostingAttendanceBizService;
import com.sqx.app.hosting.common.service.HostingAttendanceEventService;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.bo.PickupBatchVerifyBo;
import com.sqx.app.hosting.domain.bo.PickupPageBo;
import com.sqx.app.hosting.domain.bo.PickupPendingPageBo;
import com.sqx.app.hosting.domain.bo.PickupVerifyBo;
import com.sqx.app.hosting.domain.bo.TeacherTempPickupBo;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.domain.vo.PickupDetailVo;
import com.sqx.app.hosting.domain.vo.PickupRecordVo;
import com.sqx.app.hosting.domain.vo.PickupVo;
import com.sqx.app.hosting.enums.*;
import com.sqx.app.hosting.message.service.HostingNotificationService;
import com.sqx.app.hosting.pickup.service.TeacherPickupService;
import com.sqx.app.hosting.utils.HostingAvatarHelper;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.app.hosting.utils.PickupPhotoHelper;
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
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Teacher Pickup Service 服务实现。
 */
@Service
public class TeacherPickupServiceImpl implements TeacherPickupService {

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private IPickupRequestService iPickupRequestService;
    @Resource
    private IPickupVerifyRecordService iPickupVerifyRecordService;
    @Resource
    private IStudentProfileService iStudentProfileService;
    @Resource
    private IStudentPickupAuthorizationService iStudentPickupAuthorizationService;
    @Resource
    private ITeacherProfileService iTeacherProfileService;
    @Resource
    private HostingAttendanceBizService hostingAttendanceBizService;
    @Resource
    private HostingStudentStatusService hostingStudentStatusService;
    @Resource
    private HostingAttendanceEventService hostingAttendanceEventService;
    @Resource
    private HostingNotificationService hostingNotificationService;
    @Resource
    private IStudentParentRelationService iStudentParentRelationService;
    @Resource
    private IOrgClassService iOrgClassService;
    @Resource
    private IStudentGuardianService iStudentGuardianService;
    @Resource
    private IParentProfileService iParentProfileService;
    @Resource
    private HostingClassScheduleService hostingClassScheduleService;

    @Override
    public PickupDetailVo detail(Long pickupRequestId) {
        hostingContextHelper.requireTeacher();
        PickupRequest request = iPickupRequestService.getById(pickupRequestId);
        if (request == null) {
            throw new BizException(HostingError.PICKUP_NOT_FOUND);
        }
        hostingContextHelper.validateTeacherClassAccess(request.getClassId());

        PickupDetailVo vo = new PickupDetailVo();
        vo.setPickupRequestId(request.getId());
        vo.setStudentId(request.getStudentId());
        vo.setGuardianId(request.getGuardianId());
        vo.setGuardianName(request.getGuardianName());
        vo.setParentUserId(request.getParentUserId());
        vo.setRequestTime(request.getRequestTime());
        vo.setRemark(request.getRemark());
        vo.setStatus(request.getStatus());

        StudentProfile student = iStudentProfileService.getById(request.getStudentId());
        if (student != null) {
            vo.setStudentName(student.getName());
            if (student.getClassId() != null) {
                OrgClass clazz = iOrgClassService.getById(student.getClassId());
                if (clazz != null) {
                    vo.setClassName(clazz.getName());
                }
            }
        }

        if (request.getGuardianId() != null) {
            StudentGuardian guardian = iStudentGuardianService.getById(request.getGuardianId());
            if (guardian != null) {
                vo.setGuardianName(guardian.getName());
                vo.setGuardianRelation(guardian.getRelation());
                vo.setGuardianPhone(guardian.getPhone());
            }
            StudentPickupAuthorization auth = findActiveAuthorization(request.getStudentId(), request.getGuardianId());
            if (auth != null) {
                vo.setAuthType(auth.getAuthType());
                vo.setAuthTypeLabel(resolveAuthTypeLabel(auth.getAuthType()));
            } else if (isRegisteredGuardian(request.getStudentId(), request.getGuardianId())) {
                // 已登记监护人默认具备长期接送权限（授权表可能尚未初始化）
                vo.setAuthType(1);
                vo.setAuthTypeLabel(resolveAuthTypeLabel(1));
            } else {
                vo.setAuthTypeLabel("未授权");
            }
        }

        if (request.getParentUserId() != null) {
            QueryWrapper<ParentProfile> pqw = new QueryWrapper<>();
            pqw.lambda().eq(ParentProfile::getUserId, request.getParentUserId()).last("limit 1");
            ParentProfile parent = iParentProfileService.getOne(pqw);
            if (parent != null) {
                vo.setParentPhone(parent.getPhone());
            }
        }
        fillOvertimeMinutes(vo, request);
        return vo;
    }

    private void fillOvertimeMinutes(PickupDetailVo vo, PickupRequest request) {
        AttendanceRecord attendance = resolvePickupAttendance(request.getStudentId(), request);
        int overtime = attendance != null && attendance.getOvertimeMinutes() != null
                ? attendance.getOvertimeMinutes() : 0;
        if (overtime <= 0 && request.getClassId() != null) {
            LocalDateTime baseTime = request.getRequestTime() == null ? LocalDateTime.now() : request.getRequestTime();
            overtime = hostingClassScheduleService.calculateOvertimeMinutes(request.getClassId(), baseTime);
        }
        vo.setOvertimeMinutes(overtime > 0 ? overtime : null);
    }

    /**
     * 解析接送对应的入托考勤：优先申请日已入托记录，否则取近日内未离托的入托记录（支持跨天补离托）。
     */
    private AttendanceRecord resolvePickupAttendance(Long studentId, PickupRequest request) {
        if (request != null && request.getRequestTime() != null) {
            LocalDate requestDate = request.getRequestTime().toLocalDate();
            AttendanceRecord onRequestDay = hostingStudentStatusService.getTodayAttendance(studentId, requestDate);
            if (onRequestDay != null
                    && AttendanceStatus.CHECKED_IN.getCode().equals(onRequestDay.getStatus())) {
                return onRequestDay;
            }
        }
        return hostingStudentStatusService.findOpenCheckedInAttendance(studentId);
    }

    private String resolveAuthTypeLabel(Integer authType) {
        if (authType == null) {
            return "未授权";
        }
        if (authType == 1) {
            return "长期授权";
        }
        if (authType == 2) {
            return "临时授权";
        }
        if (authType == 3) {
            return "单次授权";
        }
        return "授权";
    }

    private StudentPickupAuthorization findActiveAuthorization(Long studentId, Long guardianId) {
        if (studentId == null || guardianId == null) {
            return null;
        }
        QueryWrapper<StudentPickupAuthorization> authQw = new QueryWrapper<>();
        authQw.lambda()
                .eq(StudentPickupAuthorization::getStudentId, studentId)
                .eq(StudentPickupAuthorization::getGuardianId, guardianId)
                .eq(StudentPickupAuthorization::getStatus, 1)
                .orderByDesc(StudentPickupAuthorization::getId)
                .last("limit 1");
        StudentPickupAuthorization auth = iStudentPickupAuthorizationService.getOne(authQw);
        if (auth == null) {
            return null;
        }
        LocalDateTime now = LocalDateTime.now();
        if (auth.getStartTime() != null && now.isBefore(auth.getStartTime())) {
            return null;
        }
        if (auth.getEndTime() != null && now.isAfter(auth.getEndTime())) {
            return null;
        }
        return auth;
    }

    private boolean isRegisteredGuardian(Long studentId, Long guardianId) {
        if (studentId == null || guardianId == null) {
            return false;
        }
        StudentGuardian guardian = iStudentGuardianService.getById(guardianId);
        if (guardian == null || !Objects.equals(guardian.getStudentId(), studentId)) {
            return false;
        }
        // status: 1正常 2禁用；空值按正常兼容历史数据
        return guardian.getStatus() == null || Objects.equals(guardian.getStatus(), 1);
    }

    /**
     * 接送人是否可放行：授权表有效，或已是该学员登记监护人。
     */
    private boolean isGuardianAuthorizedForPickup(Long studentId, Long guardianId) {
        return findActiveAuthorization(studentId, guardianId) != null
                || isRegisteredGuardian(studentId, guardianId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PickupVo tempPickup(TeacherTempPickupBo bo) {
        hostingContextHelper.requireTeacher();
        Long teacherId = hostingContextHelper.getCurrentUserId();
        StudentProfile student = iStudentProfileService.getById(bo.getStudentId());
        if (student == null) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }
        hostingContextHelper.validateTeacherClassAccess(student.getClassId());
        hostingStudentStatusService.validatePickupWithinContract(student.getId());

        AttendanceRecord attendance = hostingStudentStatusService.findOpenCheckedInAttendance(student.getId());
        if (attendance == null) {
            throw new BizException(HostingError.STUDENT_NOT_CHECKED_IN);
        }

        QueryWrapper<PickupRequest> pendingQw = new QueryWrapper<>();
        pendingQw.lambda()
                .eq(PickupRequest::getStudentId, student.getId())
                .eq(PickupRequest::getStatus, PickupStatus.PENDING.getCode())
                .last("limit 1");
        if (iPickupRequestService.count(pendingQw) > 0) {
            throw new BizException("该学员已有待确认接送请求");
        }

        PickupRequest request = new PickupRequest();
        request.setStudentId(student.getId());
        request.setClassId(student.getClassId());
        request.setGuardianName(StringUtils.defaultIfBlank(bo.getGuardianName(), "临时接送人"));
        request.setRequestTime(LocalDateTime.now());
        request.setStatus(PickupStatus.PENDING.getCode());
        request.setSourceType(2);
        request.setRemark(StringUtils.defaultIfBlank(bo.getRemark(),
                StringUtils.defaultIfBlank(bo.getGuardianRelation(), "教师登记临时接送")
                        + (StringUtils.isNotBlank(bo.getGuardianPhone()) ? " " + bo.getGuardianPhone() : "")));
        iPickupRequestService.save(request);

        LocalDate attendanceDate = attendance.getAttendanceDate() != null
                ? attendance.getAttendanceDate() : LocalDate.now();
        hostingAttendanceEventService.record(student.getId(), student.getClassId(), attendanceDate,
                AttendanceEventType.PICKUP, "教师登记临时接送",
                "接送人：" + request.getGuardianName(), "pickup", request.getId(),
                teacherId, HostingRoleType.TEACHER);
        notifyParents(student.getId(), MessageType.PICKUP.getCode(), "临时接送登记",
                student.getName() + " 已登记临时接送，请尽快确认", "pickup", request.getId());

        return toPickupVo(request);
    }

    @Override
    public IPage<PickupVo> pending(PickupPendingPageBo bo) {
        hostingContextHelper.requireTeacher();
        List<Long> classIds = resolveClassIds(bo.getClassId());
        if (CollectionUtils.isEmpty(classIds)) {
            Page<PickupVo> emptyPage = PageUtil.initPage(bo.getPage(), bo.getLimit());
            return PageUtil.copyPage(emptyPage, new ArrayList<>());
        }
        QueryWrapper<PickupRequest> qw = new QueryWrapper<>();
        qw.lambda()
                .in(PickupRequest::getClassId, classIds)
                .eq(PickupRequest::getStatus, PickupStatus.PENDING.getCode())
                .orderByAsc(PickupRequest::getRequestTime);
        if (StringUtils.isNotBlank(bo.getKeyword())) {
            List<Long> studentIds = searchStudentIds(bo.getKeyword().trim());
            if (CollectionUtils.isEmpty(studentIds)) {
                Page<PickupVo> emptyPage = PageUtil.initPage(bo.getPage(), bo.getLimit());
                return PageUtil.copyPage(emptyPage, new ArrayList<>());
            }
            qw.lambda().in(PickupRequest::getStudentId, studentIds);
        }
        Page<PickupRequest> page = PageUtil.initPage(bo.getPage(), bo.getLimit());
        IPage<PickupRequest> iPage = iPickupRequestService.page(page, qw);
        List<PickupVo> voList = iPage.getRecords().stream().map(this::toPickupVo).collect(Collectors.toList());
        return PageUtil.copyPage(iPage, voList);
    }

    private List<Long> searchStudentIds(String keyword) {
        QueryWrapper<StudentProfile> qw = new QueryWrapper<>();
        qw.lambda().like(StudentProfile::getName, keyword);
        return iStudentProfileService.list(qw).stream()
                .map(StudentProfile::getId)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PickupRecordVo verify(PickupVerifyBo bo) {
        hostingContextHelper.requireTeacher();
        Long teacherId = hostingContextHelper.getCurrentUserId();
        PickupRequest request = requirePendingRequest(bo.getPickupRequestId());
        hostingContextHelper.validateTeacherClassAccess(request.getClassId());

        List<String> photos = resolvePhotos(bo);
        if (CollectionUtils.isEmpty(photos)) {
            throw new BizException(HostingError.PICKUP_PHOTO_REQUIRED);
        }
        if (Objects.equals(bo.getVerifyMethod(), VerifyMethod.FACE.getCode())) {
            throw new BizException("不支持人脸核验，请使用二维码或人工核验");
        }

        StudentProfile student = iStudentProfileService.getById(request.getStudentId());
        if (student == null) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }
        AttendanceRecord attendance = resolvePickupAttendance(student.getId(), request);
        if (attendance == null) {
            throw new BizException(HostingError.STUDENT_NOT_CHECKED_IN);
        }
        LocalDate attendanceDate = attendance.getAttendanceDate() != null
                ? attendance.getAttendanceDate() : LocalDate.now();

        if (request.getGuardianId() != null && !isGuardianAuthorizedForPickup(request.getStudentId(), request.getGuardianId())) {
            // 人工核验由教师当面确认身份，允许放行；二维码等仍须有效授权
            if (!Objects.equals(bo.getVerifyMethod(), VerifyMethod.MANUAL.getCode())) {
                throw new BizException(HostingError.GUARDIAN_NOT_AUTHORIZED);
            }
        }

        request.setStatus(PickupStatus.VERIFIED.getCode());
        request.setRemark(bo.getRemark());
        iPickupRequestService.updateById(request);

        AttendanceRecord checkout = hostingAttendanceBizService.checkOut(
                student, request.getClassId(), teacherId, attendanceDate,
                HostingRoleType.TEACHER.getCode(), false);

        PickupVerifyRecord record = new PickupVerifyRecord();
        record.setPickupRequestId(request.getId());
        record.setStudentId(request.getStudentId());
        record.setGuardianId(request.getGuardianId());
        record.setGuardianName(request.getGuardianName());
        record.setVerifyMethod(bo.getVerifyMethod());
        record.setOperatorType(PickupOperatorType.TEACHER.getCode());
        record.setVerifyTeacherId(teacherId);
        record.setPhotoUrls(PickupPhotoHelper.toJson(photos));
        record.setPhotoUrl(PickupPhotoHelper.toJson(photos));
        record.setRemark(bo.getRemark());
        record.setVerifyTime(LocalDateTime.now());
        iPickupVerifyRecordService.save(record);

        hostingAttendanceEventService.record(student.getId(), request.getClassId(), attendanceDate,
                AttendanceEventType.PICKUP, "教师确认接走",
                "接送人：" + StringUtils.defaultString(request.getGuardianName(), "教师确认"),
                "pickup", record.getId(), teacherId, HostingRoleType.TEACHER);

        notifyParents(student.getId(), MessageType.PICKUP.getCode(), "学员已接走",
                student.getName() + " 已由老师确认接走", "pickup", record.getId());
        return toRecordVo(record);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchVerify(PickupBatchVerifyBo bo) {
        for (Long pickupRequestId : bo.getPickupRequestIds()) {
            PickupVerifyBo item = new PickupVerifyBo();
            item.setPickupRequestId(pickupRequestId);
            item.setVerifyMethod(VerifyMethod.MANUAL.getCode());
            item.setRemark(bo.getRemark());
            verify(item);
        }
    }

    @Override
    public IPage<PickupRecordVo> records(PickupPageBo bo) {
        hostingContextHelper.requireTeacher();
        List<Long> classIds = resolveClassIds(bo.getClassId());
        if (CollectionUtils.isEmpty(classIds)) {
            Page<PickupVerifyRecord> empty = PageUtil.initPage(bo.getPage(), bo.getLimit());
            return PageUtil.copyPage(empty, new ArrayList<>());
        }

        Page<PickupVerifyRecord> page = PageUtil.initPage(bo.getPage(), bo.getLimit());
        QueryWrapper<PickupVerifyRecord> qw = new QueryWrapper<>();
        qw.lambda()
                .exists("select 1 from pickup_request pr where pr.id = pickup_verify_record.pickup_request_id and pr.class_id in (" +
                        classIds.stream().map(String::valueOf).collect(Collectors.joining(",")) + ")")
                .orderByDesc(PickupVerifyRecord::getVerifyTime);
        if (StringUtils.isNotBlank(bo.getRecordDate())) {
            LocalDate recordDate = LocalDate.parse(bo.getRecordDate());
            qw.lambda()
                    .ge(PickupVerifyRecord::getVerifyTime, recordDate.atStartOfDay())
                    .lt(PickupVerifyRecord::getVerifyTime, recordDate.plusDays(1).atStartOfDay());
        }
        IPage<PickupVerifyRecord> iPage = iPickupVerifyRecordService.page(page, qw);
        List<PickupRecordVo> voList = iPage.getRecords().stream().map(this::toRecordVo).collect(Collectors.toList());
        return PageUtil.copyPage(iPage, voList);
    }

    private PickupRequest requirePendingRequest(Long pickupRequestId) {
        PickupRequest request = iPickupRequestService.getById(pickupRequestId);
        if (Objects.isNull(request)) {
            throw new BizException(HostingError.PICKUP_NOT_FOUND);
        }
        if (!PickupStatus.PENDING.getCode().equals(request.getStatus())) {
            throw new BizException(HostingError.PICKUP_NOT_FOUND);
        }
        return request;
    }

    private List<String> resolvePhotos(PickupVerifyBo bo) {
        return PickupPhotoHelper.mergePhotos(bo.getPhotoUrls(), bo.getPhotoUrl());
    }

    private List<Long> resolveClassIds(Long classId) {
        Long resolvedClassId = hostingContextHelper.resolveTeacherClassId(classId);
        return Collections.singletonList(resolvedClassId);
    }

    private void notifyParents(Long studentId, String msgType, String title, String content, String bizType, Long bizId) {
        QueryWrapper<StudentParentRelation> qw = new QueryWrapper<>();
        qw.lambda().eq(StudentParentRelation::getStudentId, studentId);
        for (StudentParentRelation relation : iStudentParentRelationService.list(qw)) {
            hostingNotificationService.send(relation.getParentUserId(), studentId, HostingRoleType.PARENT.getCode(),
                    msgType, title, content, bizType, bizId, "/pages/message/index");
        }
    }

    private PickupVo toPickupVo(PickupRequest request) {
        PickupVo vo = new PickupVo();
        BeanUtils.copyProperties(request, vo);
        StudentProfile student = iStudentProfileService.getById(request.getStudentId());
        if (Objects.nonNull(student)) {
            vo.setStudentName(student.getName());
        }
        AttendanceRecord attendance = hostingStudentStatusService.findOpenCheckedInAttendance(request.getStudentId());
        if (attendance != null) {
            vo.setOvertimeMinutes(attendance.getOvertimeMinutes());
        }
        return vo;
    }

    private PickupRecordVo toRecordVo(PickupVerifyRecord record) {
        PickupRecordVo vo = new PickupRecordVo();
        BeanUtils.copyProperties(record, vo);
        // 核验记录本身无申请状态字段；出现在记录列表即视为已核验
        vo.setStatus(PickupStatus.VERIFIED.getCode());
        vo.setStatusText(PickupStatus.VERIFIED.getDesc());
        if (record.getPickupRequestId() != null) {
            PickupRequest request = iPickupRequestService.getById(record.getPickupRequestId());
            if (request != null) {
                vo.setStatus(request.getStatus());
                vo.setStatusText(resolvePickupStatusText(request.getStatus()));
                vo.setRequestTime(request.getRequestTime());
            }
        }
        List<String> photos = PickupPhotoHelper.parsePhotos(record.getPhotoUrls(), record.getPhotoUrl());
        vo.setPhotoUrls(photos);
        vo.setPhotoUrl(CollectionUtils.isEmpty(photos) ? null : photos.get(0));
        StudentProfile student = iStudentProfileService.getById(record.getStudentId());
        if (Objects.nonNull(student)) {
            vo.setStudentName(student.getName());
            vo.setStudentNo(student.getStudentNo());
            vo.setStudentAvatar(HostingAvatarHelper.resolve(student.getAvatar()));
            if (student.getClassId() != null) {
                OrgClass clazz = iOrgClassService.getById(student.getClassId());
                if (clazz != null) {
                    vo.setClassName(clazz.getName());
                }
            }
        }
        if (Objects.equals(record.getOperatorType(), PickupOperatorType.PARENT.getCode())) {
            vo.setVerifyTeacherName("家长确认");
        } else if (Objects.nonNull(record.getVerifyTeacherId())) {
            QueryWrapper<TeacherProfile> tqw = new QueryWrapper<>();
            tqw.lambda().eq(TeacherProfile::getUserId, record.getVerifyTeacherId()).last("limit 1");
            TeacherProfile teacher = iTeacherProfileService.getOne(tqw);
            if (Objects.nonNull(teacher)) {
                vo.setVerifyTeacherName(teacher.getName());
            }
        }
        return vo;
    }

    private String resolvePickupStatusText(Integer status) {
        if (PickupStatus.PENDING.getCode().equals(status)) {
            return "待确认";
        }
        if (PickupStatus.VERIFIED.getCode().equals(status)) {
            return PickupStatus.VERIFIED.getDesc();
        }
        if (PickupStatus.REJECTED.getCode().equals(status)) {
            return PickupStatus.REJECTED.getDesc();
        }
        if (PickupStatus.EXPIRED.getCode().equals(status)) {
            return PickupStatus.EXPIRED.getDesc();
        }
        return "已核验";
    }
}
