package com.sqx.app.hosting.pickup.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sqx.app.hosting.common.service.HostingAttendanceBizService;
import com.sqx.app.hosting.common.service.HostingAttendanceEventService;
import com.sqx.app.hosting.common.service.HostingStudentStatusService;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.bo.ParentPickupConfirmBo;
import com.sqx.app.hosting.domain.bo.ParentPickupQrBo;
import com.sqx.app.hosting.domain.bo.ParentPickupRequestBo;
import com.sqx.app.hosting.domain.bo.PickupPageBo;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.domain.vo.PickupQrVo;
import com.sqx.app.hosting.domain.vo.PickupRecordVo;
import com.sqx.app.hosting.enums.*;
import com.sqx.app.hosting.message.service.HostingNotificationService;
import com.sqx.app.hosting.pickup.service.ParentPickupService;
import com.sqx.app.hosting.utils.HostingAvatarHelper;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.app.hosting.utils.PickupPhotoHelper;
import com.sqx.app.hosting.utils.PickupQrHelper;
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
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 家长端接送服务实现。
 */
@Service
public class ParentPickupServiceImpl implements ParentPickupService {

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private IStudentProfileService studentProfileService;
    @Resource
    private IStudentGuardianService studentGuardianService;
    @Resource
    private IPickupRequestService pickupRequestService;
    @Resource
    private IPickupVerifyRecordService pickupVerifyRecordService;
    @Resource
    private IStudentPickupAuthorizationService studentPickupAuthorizationService;
    @Resource
    private IOrgClassService orgClassService;
    @Resource
    private HostingAttendanceBizService hostingAttendanceBizService;
    @Resource
    private HostingStudentStatusService hostingStudentStatusService;
    @Resource
    private HostingAttendanceEventService hostingAttendanceEventService;
    @Resource
    private HostingNotificationService hostingNotificationService;
    @Resource
    private ITeacherProfileService teacherProfileService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PickupQrVo request(ParentPickupRequestBo bo) {
        hostingContextHelper.requireParent();
        hostingContextHelper.validateParentStudentAccess(bo.getStudentId());
        Long parentUserId = hostingContextHelper.getCurrentUserId();

        StudentProfile student = studentProfileService.getById(bo.getStudentId());
        if (student == null) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }
        hostingStudentStatusService.validatePickupWithinContract(student.getId());
        AttendanceRecord attendance = hostingStudentStatusService.findOpenCheckedInAttendance(student.getId());
        if (attendance == null) {
            throw new BizException(HostingError.STUDENT_NOT_CHECKED_IN);
        }

        QueryWrapper<PickupRequest> pendingQw = new QueryWrapper<>();
        pendingQw.lambda()
                .eq(PickupRequest::getStudentId, student.getId())
                .eq(PickupRequest::getStatus, PickupStatus.PENDING.getCode())
                .orderByDesc(PickupRequest::getId)
                .last("limit 1");
        PickupRequest existing = pickupRequestService.getOne(pendingQw);
        if (existing != null) {
            return buildQrVo(student, existing);
        }

        StudentGuardian guardian = resolveGuardian(student.getId(), bo.getGuardianId());

        PickupRequest request = new PickupRequest();
        request.setStudentId(student.getId());
        request.setClassId(student.getClassId());
        request.setGuardianId(guardian == null ? null : guardian.getId());
        request.setGuardianName(guardian == null ? "家长" : guardian.getName());
        request.setParentUserId(parentUserId);
        request.setRequestTime(LocalDateTime.now());
        request.setStatus(PickupStatus.PENDING.getCode());
        request.setSourceType(1);
        request.setRemark(bo.getRemark());
        pickupRequestService.save(request);

        ensureAuthorization(student.getId(), guardian == null ? null : guardian.getId());

        LocalDate attendanceDate = attendance.getAttendanceDate() != null
                ? attendance.getAttendanceDate() : LocalDate.now();
        hostingAttendanceEventService.record(student.getId(), student.getClassId(), attendanceDate,
                AttendanceEventType.PICKUP, "家长发起接送",
                "接送人：" + StringUtils.defaultString(request.getGuardianName(), "家长"),
                "pickup", request.getId(), parentUserId, HostingRoleType.PARENT);

        hostingNotificationService.notifyTeachersByStudent(student.getId(), MessageType.PICKUP.getCode(),
                "新的接送请求", student.getName() + " 的家长已发起接送，请及时确认",
                "pickup", request.getId(), "/packageWork/pages/pickup/index");
        return buildQrVo(student, request);
    }

    @Override
    public PickupQrVo qrCode(ParentPickupQrBo bo) {
        hostingContextHelper.requireParent();
        hostingContextHelper.validateParentStudentAccess(bo.getStudentId());
        StudentProfile student = studentProfileService.getById(bo.getStudentId());
        if (student == null) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }
        PickupRequest request;
        if (bo.getPickupRequestId() != null) {
            request = pickupRequestService.getById(bo.getPickupRequestId());
            if (request == null || !Objects.equals(request.getStudentId(), student.getId())) {
                throw new BizException(HostingError.PICKUP_NOT_FOUND);
            }
        } else {
            QueryWrapper<PickupRequest> pendingQw = new QueryWrapper<>();
            pendingQw.lambda()
                    .eq(PickupRequest::getStudentId, student.getId())
                    .eq(PickupRequest::getStatus, PickupStatus.PENDING.getCode())
                    .orderByDesc(PickupRequest::getId)
                    .last("limit 1");
            request = pickupRequestService.getOne(pendingQw);
            if (request == null) {
                throw new BizException("暂无待确认的接送请求，请先发起接送");
            }
        }
        return buildQrVo(student, request);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirm(ParentPickupConfirmBo bo) {
        hostingContextHelper.requireParent();
        hostingContextHelper.validateParentStudentAccess(bo.getStudentId());
        Long parentUserId = hostingContextHelper.getCurrentUserId();

        StudentProfile student = studentProfileService.getById(bo.getStudentId());
        if (student == null) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }
        hostingStudentStatusService.validatePickupWithinContract(student.getId());

        StudentGuardian guardian = resolveGuardian(student.getId(), bo.getGuardianId());

        // 若家长已发起待确认接送，优先核销该请求，避免重复建单
        QueryWrapper<PickupRequest> pendingQw = new QueryWrapper<>();
        pendingQw.lambda()
                .eq(PickupRequest::getStudentId, student.getId())
                .eq(PickupRequest::getStatus, PickupStatus.PENDING.getCode())
                .orderByDesc(PickupRequest::getId)
                .last("limit 1");
        PickupRequest request = pickupRequestService.getOne(pendingQw);

        AttendanceRecord attendance = resolvePickupAttendance(student.getId(), request);
        if (attendance == null) {
            throw new BizException(HostingError.STUDENT_NOT_CHECKED_IN);
        }
        LocalDate attendanceDate = attendance.getAttendanceDate() != null
                ? attendance.getAttendanceDate() : LocalDate.now();

        if (request == null) {
            request = new PickupRequest();
            request.setStudentId(student.getId());
            request.setClassId(student.getClassId());
            request.setGuardianId(guardian == null ? null : guardian.getId());
            request.setGuardianName(guardian == null ? "家长" : guardian.getName());
            request.setParentUserId(parentUserId);
            request.setRequestTime(LocalDateTime.now());
            request.setStatus(PickupStatus.VERIFIED.getCode());
            request.setSourceType(1);
            request.setRemark(bo.getRemark());
            pickupRequestService.save(request);
        } else {
            if (guardian != null) {
                request.setGuardianId(guardian.getId());
                request.setGuardianName(guardian.getName());
            }
            request.setStatus(PickupStatus.VERIFIED.getCode());
            request.setRemark(StringUtils.defaultIfBlank(bo.getRemark(), request.getRemark()));
            pickupRequestService.updateById(request);
        }

        hostingAttendanceBizService.checkOut(student, student.getClassId(), parentUserId, attendanceDate,
                HostingRoleType.PARENT.getCode(), true);

        PickupVerifyRecord record = new PickupVerifyRecord();
        record.setPickupRequestId(request.getId());
        record.setStudentId(student.getId());
        record.setGuardianId(request.getGuardianId());
        record.setGuardianName(request.getGuardianName());
        record.setVerifyMethod(VerifyMethod.MANUAL.getCode());
        record.setOperatorType(PickupOperatorType.PARENT.getCode());
        // 家长自行确认：不强制核验教师；兼容旧库 verify_teacher_id NOT NULL 时写入家长用户ID
        record.setVerifyTeacherId(parentUserId);
        record.setPickupRelation(guardian == null ? null : guardian.getRelation());
        record.setRemark(bo.getRemark());
        record.setVerifyTime(LocalDateTime.now());
        pickupVerifyRecordService.save(record);

        hostingAttendanceEventService.record(student.getId(), student.getClassId(), attendanceDate,
                AttendanceEventType.PICKUP, "家长确认接走",
                "接送人：" + StringUtils.defaultString(request.getGuardianName(), "家长"),
                "pickup", record.getId(), parentUserId, HostingRoleType.PARENT);

        hostingNotificationService.notifyTeachersByStudent(student.getId(), MessageType.PICKUP.getCode(),
                "家长确认接走", student.getName() + " 已由家长确认接走",
                "pickup", record.getId(), "/packageWork/pages/pickup/index");
    }

    @Override
    public IPage<PickupRecordVo> records(PickupPageBo bo) {
        hostingContextHelper.requireParent();
        List<Long> studentIds = hostingContextHelper.getParentStudentIds();
        if (CollectionUtils.isEmpty(studentIds)) {
            Page<PickupRequest> empty = PageUtil.initPage(bo.getPage(), bo.getLimit());
            return PageUtil.copyPage(empty, new ArrayList<>());
        }
        if (bo.getStudentId() != null) {
            hostingContextHelper.validateParentStudentAccess(bo.getStudentId());
            studentIds = java.util.Collections.singletonList(bo.getStudentId());
        }

        Page<PickupRequest> page = PageUtil.initPage(bo.getPage(), bo.getLimit());
        QueryWrapper<PickupRequest> qw = new QueryWrapper<>();
        if (StringUtils.isNotBlank(bo.getRecordDate())) {
            LocalDate recordDate = LocalDate.parse(bo.getRecordDate());
            qw.lambda()
                    .in(PickupRequest::getStudentId, studentIds)
                    .ge(PickupRequest::getRequestTime, recordDate.atStartOfDay())
                    .lt(PickupRequest::getRequestTime, recordDate.plusDays(1).atStartOfDay())
                    .orderByDesc(PickupRequest::getRequestTime)
                    .orderByDesc(PickupRequest::getId);
        } else {
            qw.lambda()
                    .in(PickupRequest::getStudentId, studentIds)
                    .orderByDesc(PickupRequest::getRequestTime)
                    .orderByDesc(PickupRequest::getId);
        }
        IPage<PickupRequest> iPage = pickupRequestService.page(page, qw);
        List<PickupRecordVo> voList = iPage.getRecords().stream().map(this::toRequestRecordVo).collect(Collectors.toList());
        return PageUtil.copyPage(iPage, voList);
    }

    /**
     * 按接送申请展示记录：有申请即展示，状态随核验/拒绝/过期变更。
     */
    private PickupRecordVo toRequestRecordVo(PickupRequest request) {
        PickupRecordVo vo = new PickupRecordVo();
        vo.setId(request.getId());
        vo.setPickupRequestId(request.getId());
        vo.setStudentId(request.getStudentId());
        vo.setGuardianName(request.getGuardianName());
        vo.setStatus(request.getStatus());
        vo.setStatusText(resolvePickupStatusText(request.getStatus()));
        vo.setRequestTime(request.getRequestTime());
        vo.setRemark(request.getRemark());

        StudentProfile student = studentProfileService.getById(request.getStudentId());
        if (student != null) {
            vo.setStudentName(student.getName());
            vo.setStudentNo(student.getStudentNo());
            vo.setStudentAvatar(HostingAvatarHelper.resolve(student.getAvatar()));
            if (student.getClassId() != null) {
                OrgClass clazz = orgClassService.getById(student.getClassId());
                if (clazz != null) {
                    vo.setClassName(clazz.getName());
                }
            }
        }
        if (StringUtils.isBlank(vo.getGuardianName()) && request.getGuardianId() != null) {
            StudentGuardian guardian = studentGuardianService.getById(request.getGuardianId());
            if (guardian != null) {
                vo.setGuardianName(guardian.getName());
            }
        }

        PickupVerifyRecord verify = pickupVerifyRecordService.getOne(new QueryWrapper<PickupVerifyRecord>().lambda()
                .eq(PickupVerifyRecord::getPickupRequestId, request.getId())
                .orderByDesc(PickupVerifyRecord::getId)
                .last("limit 1"));
        if (verify != null) {
            List<String> photos = PickupPhotoHelper.parsePhotos(verify.getPhotoUrls(), verify.getPhotoUrl());
            vo.setPhotoUrls(photos);
            vo.setPhotoUrl(CollectionUtils.isEmpty(photos) ? null : photos.get(0));
            vo.setVerifyMethod(verify.getVerifyMethod());
            vo.setVerifyTime(verify.getVerifyTime());
            if (Objects.equals(verify.getOperatorType(), PickupOperatorType.PARENT.getCode())) {
                vo.setVerifyTeacherName("家长确认");
            } else if (verify.getVerifyTeacherId() != null) {
                TeacherProfile teacher = teacherProfileService.getOne(new QueryWrapper<TeacherProfile>().lambda()
                        .eq(TeacherProfile::getUserId, verify.getVerifyTeacherId())
                        .last("limit 1"));
                if (teacher != null) {
                    vo.setVerifyTeacherName(teacher.getName());
                } else {
                    vo.setVerifyTeacherName("教师核验");
                }
            } else {
                vo.setVerifyTeacherName("教师核验");
            }
        } else if (PickupStatus.VERIFIED.getCode().equals(request.getStatus())) {
            vo.setVerifyTime(request.getUpdateTime() != null ? request.getUpdateTime() : request.getRequestTime());
        }
        return vo;
    }

    private String resolvePickupStatusText(Integer status) {
        if (PickupStatus.PENDING.getCode().equals(status)) {
            return PickupStatus.PENDING.getDesc();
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
        return "未知";
    }

    private PickupQrVo buildQrVo(StudentProfile student, PickupRequest request) {
        PickupQrVo vo = new PickupQrVo();
        vo.setPickupRequestId(request.getId());
        vo.setStudentId(student.getId());
        vo.setStudentName(student.getName());
        if (student.getClassId() != null) {
            OrgClass clazz = orgClassService.getById(student.getClassId());
            if (clazz != null) {
                vo.setClassName(clazz.getName());
            }
        }
        vo.setGuardianId(request.getGuardianId());
        vo.setGuardianName(request.getGuardianName());
        if (request.getGuardianId() != null) {
            StudentGuardian guardian = studentGuardianService.getById(request.getGuardianId());
            if (guardian != null) {
                vo.setGuardianName(guardian.getName());
                vo.setGuardianRelation(guardian.getRelation());
            }
        }
        String token = resolveAuthToken(student.getId(), request.getGuardianId());
        vo.setQrContent(PickupQrHelper.encode(request.getId(), student.getId(), request.getGuardianId(), token));
        vo.setTip("可出示给老师扫码核验，也可由家长在App内确认接走");
        return vo;
    }

    private String newAuthToken() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }

    private StudentGuardian resolveGuardian(Long studentId, Long guardianId) {
        if (guardianId == null) {
            return null;
        }
        StudentGuardian guardian = studentGuardianService.getById(guardianId);
        if (guardian == null || !Objects.equals(guardian.getStudentId(), studentId)) {
            throw new BizException(HostingError.GUARDIAN_NOT_AUTHORIZED);
        }
        return guardian;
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

    private void ensureAuthorization(Long studentId, Long guardianId) {
        if (studentId == null || guardianId == null) {
            return;
        }
        QueryWrapper<StudentPickupAuthorization> authQw = new QueryWrapper<>();
        authQw.lambda()
                .eq(StudentPickupAuthorization::getStudentId, studentId)
                .eq(StudentPickupAuthorization::getGuardianId, guardianId)
                .eq(StudentPickupAuthorization::getStatus, 1)
                .last("limit 1");
        StudentPickupAuthorization auth = studentPickupAuthorizationService.getOne(authQw);
        if (auth != null) {
            if (StringUtils.isBlank(auth.getAuthCode())) {
                auth.setAuthCode(newAuthToken());
                studentPickupAuthorizationService.updateById(auth);
            }
            return;
        }
        StudentPickupAuthorization created = new StudentPickupAuthorization();
        created.setStudentId(studentId);
        created.setGuardianId(guardianId);
        created.setAuthType(1);
        created.setAuthCode(newAuthToken());
        created.setStatus(1);
        created.setStartTime(LocalDateTime.now());
        studentPickupAuthorizationService.save(created);
    }

    private String resolveAuthToken(Long studentId, Long guardianId) {
        if (studentId == null || guardianId == null) {
            return newAuthToken();
        }
        QueryWrapper<StudentPickupAuthorization> authQw = new QueryWrapper<>();
        authQw.lambda()
                .eq(StudentPickupAuthorization::getStudentId, studentId)
                .eq(StudentPickupAuthorization::getGuardianId, guardianId)
                .eq(StudentPickupAuthorization::getStatus, 1)
                .orderByDesc(StudentPickupAuthorization::getId)
                .last("limit 1");
        StudentPickupAuthorization auth = studentPickupAuthorizationService.getOne(authQw);
        if (auth == null) {
            ensureAuthorization(studentId, guardianId);
            auth = studentPickupAuthorizationService.getOne(authQw);
        }
        if (auth != null && StringUtils.isNotBlank(auth.getAuthCode())) {
            return auth.getAuthCode();
        }
        return newAuthToken();
    }
}
