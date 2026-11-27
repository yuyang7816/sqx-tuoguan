package com.sqx.app.hosting.teacher.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.base.user.db.service.IUserService;
import com.sqx.app.base.user.domain.entity.UserEntity;
import com.sqx.app.hosting.domain.bo.HostingSettingsUpdateBo;
import com.sqx.app.hosting.domain.bo.SwitchCampusBo;
import com.sqx.app.hosting.domain.bo.SwitchClassBo;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.domain.vo.ClassBriefVo;
import com.sqx.app.hosting.domain.vo.DashboardReminderVo;
import com.sqx.app.hosting.domain.vo.DashboardShortcutVo;
import com.sqx.app.hosting.domain.vo.TeacherGradeClassGroupVo;
import com.sqx.app.hosting.domain.vo.OrgHierarchyVo;
import com.sqx.app.hosting.domain.vo.TeacherBindInfoVo;
import com.sqx.app.hosting.domain.vo.TeacherDashboardVo;
import com.sqx.app.hosting.domain.vo.HostingSettingsVo;
import com.sqx.app.hosting.domain.vo.TeacherShareInfoVo;
import com.sqx.app.hosting.enums.AttendanceStatus;
import com.sqx.app.hosting.enums.ClassStatus;
import com.sqx.app.hosting.enums.HomeworkStatus;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.app.hosting.enums.LeaveStatus;
import com.sqx.app.hosting.common.service.HostingClassScheduleService;
import com.sqx.app.hosting.common.service.HostingStudentStatusService;
import com.sqx.app.hosting.enums.PickupStatus;
import com.sqx.app.hosting.enums.StudentStatus;
import com.sqx.app.hosting.errorbook.service.TeacherErrorBookService;
import com.sqx.app.hosting.org.service.HostingOrgBindService;
import com.sqx.app.hosting.teacher.service.TeacherHomeService;
import com.sqx.app.hosting.utils.HostingAvatarHelper;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.common.core.exception.BizException;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Teacher Home Service 服务实现。
 */
@Service
public class TeacherHomeServiceImpl implements TeacherHomeService {

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private ITeacherProfileService iTeacherProfileService;
    @Resource
    private IOrgClassService iOrgClassService;
    @Resource
    private IStudentClassRelationService iStudentClassRelationService;
    @Resource
    private IAttendanceRecordService iAttendanceRecordService;
    @Resource
    private ILeaveRequestService iLeaveRequestService;
    @Resource
    private IPickupRequestService iPickupRequestService;
    @Resource
    private IHomeworkSubmissionService iHomeworkSubmissionService;
    @Resource
    private IHomeworkTaskService iHomeworkTaskService;
    @Resource
    private IHostingMessageNotificationService iHostingMessageNotificationService;
    @Resource
    private IOrgInstitutionService iOrgInstitutionService;
    @Resource
    private IOrgGradeService iOrgGradeService;
    @Resource
    private IOrgCampusService iOrgCampusService;
    @Resource
    private ITeacherCampusService iTeacherCampusService;
    @Resource
    private HostingOrgBindService hostingOrgBindService;
    @Resource
    private IUserService userService;
    @Resource
    private IStudentProfileService iStudentProfileService;
    @Resource
    private HostingClassScheduleService hostingClassScheduleService;
    @Resource
    private HostingStudentStatusService hostingStudentStatusService;
    @Resource
    private TeacherErrorBookService teacherErrorBookService;

    @Override
    public TeacherDashboardVo dashboard() {
        hostingContextHelper.requireTeacher();
        Long userId = hostingContextHelper.getCurrentUserId();
        TeacherProfile profile = ensureDefaultCurrentClass(ensureDefaultCurrentCampus(getTeacherProfile(userId)));
        List<Long> scopedClassIds = resolveScopedClassIds(profile);
        LocalDate today = LocalDate.now();

        TeacherDashboardVo vo = new TeacherDashboardVo();
        if (Objects.nonNull(profile)) {
            vo.setTeacherName(profile.getName());
            vo.setAvatar(HostingAvatarHelper.resolve(profile.getAvatar()));
            fillCurrentClassInfo(vo, profile.getCurrentClassId());
            fillCurrentCampusInfo(vo, profile.getCampusId());
        }

        List<ClassBriefVo> classes = loadClasses(hostingContextHelper.getTeacherClassIds(), profile);
        vo.setClasses(classes);

        List<Long> studentIds = getStudentIdsByClasses(scopedClassIds);
        vo.setTotalStudents(studentIds.size());
        vo.setCheckedInCount(countAttendance(studentIds, today, AttendanceStatus.CHECKED_IN.getCode()));
        vo.setLeaveCount(countLeave(studentIds));
        vo.setPendingPickupCount(countPickup(scopedClassIds, PickupStatus.PENDING.getCode()));
        vo.setPendingReviewCount(countPendingReview(scopedClassIds));
        vo.setPendingCorrectCount(teacherErrorBookService.countPendingCorrect());
        vo.setUnreadCount(countUnread(userId));
        vo.setReminders(buildReminders(vo, scopedClassIds, today));
        vo.setShortcuts(buildShortcuts());
        return vo;
    }

    private List<DashboardReminderVo> buildReminders(TeacherDashboardVo dashboard, List<Long> classIds, LocalDate today) {
        List<DashboardReminderVo> reminders = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        DashboardReminderVo attendanceReminder = buildAttendanceReminder(classIds, today, now);
        if (attendanceReminder != null) {
            reminders.add(attendanceReminder);
        }

        if (dashboard.getLeaveCount() != null && dashboard.getLeaveCount() > 0) {
            DashboardReminderVo item = new DashboardReminderVo();
            item.setId("leave");
            item.setTitle("请假审批");
            item.setDesc(dashboard.getLeaveCount() + " 条请假单待处理");
            item.setAction("审核");
			item.setAccent("orange");
            item.setIcon("file-text");
            item.setPage("/packageWork/pages/leave/list");
            reminders.add(item);
        }

        DetainedSummary detainedSummary = summarizeDetainedStudents(classIds, now);
        if (detainedSummary.count > 0) {
            DashboardReminderVo item = new DashboardReminderVo();
            item.setId("detained");
            item.setTitle("滞留学员提醒 (" + detainedSummary.count + "人)");
            item.setDesc(detainedSummary.maxOvertimeMinutes > 0
                    ? "已超过最晚离托时间 " + detainedSummary.maxOvertimeMinutes + " 分钟"
                    : "仍有学员超过离托时间未接走");
            item.setAction("查看");
            item.setAccent("orange");
            item.setIcon("warning");
            item.setPage("/packageWork/pages/pickup/index");
            reminders.add(item);
        } else if (dashboard.getPendingPickupCount() != null && dashboard.getPendingPickupCount() > 0) {
            DashboardReminderVo item = new DashboardReminderVo();
            item.setId("pickup");
            item.setTitle("离托接送");
            item.setDesc(dashboard.getPendingPickupCount() + " 位学员待接送确认");
            item.setAction("查看");
            item.setAccent("orange");
            item.setIcon("warning");
            item.setPage("/packageWork/pages/pickup/index");
            reminders.add(item);
        }

        if (dashboard.getPendingReviewCount() != null && dashboard.getPendingReviewCount() > 0) {
            DashboardReminderVo item = new DashboardReminderVo();
            item.setId("homework");
            item.setTitle("待改作业");
            item.setDesc(dashboard.getPendingReviewCount() + " 份作业待批改");
            item.setAction("批改");
            item.setAccent("orange");
            item.setIcon("edit-pen");
            item.setPage("/packageWork/pages/homework/list");
            reminders.add(item);
        }

        if (dashboard.getPendingCorrectCount() != null && dashboard.getPendingCorrectCount() > 0) {
            DashboardReminderVo item = new DashboardReminderVo();
            item.setId("errorbook");
            item.setTitle("待核销错题");
            item.setDesc(dashboard.getPendingCorrectCount() + " 道错题订正待核销");
            item.setAction("核销");
            item.setAccent("orange");
            item.setIcon("file-text");
            item.setPage("/packageWork/pages/error/pending");
            reminders.add(item);
        }

        if (reminders.isEmpty()) {
            DashboardReminderVo item = new DashboardReminderVo();
            item.setId("attendance");
            item.setTitle("考勤管理");
            item.setDesc("查看今日考勤情况");
            item.setAction("去处理");
            item.setAccent("orange");
            item.setIcon("clock");
            item.setPage("/packageWork/pages/attendance/list");
            reminders.add(item);
        }
        return reminders;
    }

    private DashboardReminderVo buildAttendanceReminder(List<Long> classIds, LocalDate today, LocalDateTime now) {
        if (CollectionUtils.isEmpty(classIds)) {
            return null;
        }
        for (Long classId : classIds) {
            if (!hostingClassScheduleService.isPastCheckinDeadline(classId, now)) {
                continue;
            }
            List<Long> studentIds = getStudentIdsByClasses(Collections.singletonList(classId));
            if (CollectionUtils.isEmpty(studentIds)) {
                continue;
            }
            int checkedIn = countAttendance(studentIds, today, AttendanceStatus.CHECKED_IN.getCode());
            int onLeave = countAttendance(studentIds, today, AttendanceStatus.LEAVE.getCode())
                    + countAttendance(studentIds, today, AttendanceStatus.SICK_LEAVE.getCode());
            int missing = studentIds.size() - checkedIn - onLeave;
            if (missing <= 0) {
                continue;
            }
            OrgClass clazz = iOrgClassService.getById(classId);
            DashboardReminderVo item = new DashboardReminderVo();
            item.setId("attendance-" + classId);
            item.setTitle((clazz == null ? "班级" : clazz.getName()) + " 尚有 " + missing + " 人未考勤");
            item.setDesc("请尽快完成入托签到");
            item.setAction("去处理");
            item.setAccent("orange");
            item.setIcon("clock");
            item.setPage("/packageWork/pages/attendance/list");
            return item;
        }
        return null;
    }

    private DetainedSummary summarizeDetainedStudents(List<Long> classIds, LocalDateTime now) {
        DetainedSummary summary = new DetainedSummary();
        if (CollectionUtils.isEmpty(classIds)) {
            return summary;
        }
        LocalDate today = now.toLocalDate();
        for (Long classId : classIds) {
            if (!hostingClassScheduleService.isPastClassEnd(classId, now)) {
                continue;
            }
            List<Long> studentIds = getStudentIdsByClasses(Collections.singletonList(classId));
            for (Long studentId : studentIds) {
                StudentProfile student = iStudentProfileService.getById(studentId);
                if (student == null) {
                    continue;
                }
                StudentStatus studentStatus = hostingStudentStatusService.resolveToday(student);
                if (studentStatus != StudentStatus.CHECKED_IN && studentStatus != StudentStatus.OVERTIME) {
                    continue;
                }
                AttendanceRecord attendance = hostingStudentStatusService.getTodayAttendance(studentId, today);
                if (attendance == null || !AttendanceStatus.CHECKED_IN.getCode().equals(attendance.getStatus())) {
                    continue;
                }
                QueryWrapper<PickupRequest> pickupQw = new QueryWrapper<>();
                pickupQw.lambda()
                        .eq(PickupRequest::getStudentId, studentId)
                        .eq(PickupRequest::getStatus, PickupStatus.PENDING.getCode())
                        .last("limit 1");
                int overtime = attendance.getOvertimeMinutes() == null ? 0 : attendance.getOvertimeMinutes();
                if (overtime <= 0) {
                    overtime = hostingClassScheduleService.calculateOvertimeMinutes(classId, now);
                }
                if (overtime <= 0 && iPickupRequestService.count(pickupQw) == 0) {
                    continue;
                }
                summary.count++;
                summary.maxOvertimeMinutes = Math.max(summary.maxOvertimeMinutes, overtime);
            }
        }
        return summary;
    }

    private static class DetainedSummary {
        private int count;
        private int maxOvertimeMinutes;
    }

    private List<DashboardShortcutVo> buildShortcuts() {
        List<DashboardShortcutVo> shortcuts = new ArrayList<>();
        shortcuts.add(shortcut("学生考勤", "checkmark-circle", "var(--teacher-primary)", "/packageWork/pages/attendance/list"));
        shortcuts.add(shortcut("接送管理", "car", "var(--teacher-primary)", "/packageWork/pages/pickup/index"));
        shortcuts.add(shortcut("作业", "file-text", "var(--teacher-primary)", "/packageWork/pages/homework/list"));
        shortcuts.add(shortcut("学员档案", "account", "var(--teacher-primary)", "/pages/student/list"));
        shortcuts.add(shortcut("错题本", "edit-pen", "var(--teacher-primary)", "/packageStudent/pages/errorbook/index"));
        return shortcuts;
    }

    private DashboardShortcutVo shortcut(String title, String icon, String color, String page) {
        DashboardShortcutVo vo = new DashboardShortcutVo();
        vo.setTitle(title);
        vo.setIcon(icon);
        vo.setColor(color);
        vo.setPage(page);
        return vo;
    }

    @Override
    public TeacherBindInfoVo bindInfo() {
        hostingContextHelper.requireTeacher();
        Long userId = hostingContextHelper.getCurrentUserId();
        TeacherProfile profile = getTeacherProfile(userId);
        TeacherBindInfoVo vo = new TeacherBindInfoVo();
        if (profile == null) {
            return vo;
        }
        vo.setTeacherId(profile.getId());
        vo.setTeacherUserId(profile.getUserId());
        vo.setTeacherName(profile.getName());
        vo.setPhone(profile.getPhone());
        vo.setAvatar(HostingAvatarHelper.resolve(profile.getAvatar()));
        vo.setCurrentClassId(profile.getCurrentClassId());
        vo.setCampusId(profile.getCampusId());
        if (profile.getCampusId() != null) {
            OrgCampus campus = iOrgCampusService.getById(profile.getCampusId());
            vo.setCampusName(campus == null ? "" : campus.getName());
        }
        if (profile.getCurrentClassId() != null) {
            try {
                OrgHierarchyVo current = hostingOrgBindService.buildHierarchyByClassId(profile.getCurrentClassId());
                vo.setSchoolId(current.getSchoolId());
                vo.setSchoolName(current.getSchoolName());
                vo.setCurrentClassName(current.getClassName());
            } catch (BizException ex) {
                // 当前班级已删除时降级为空，避免整页失败
                vo.setCurrentClassId(null);
                vo.setCurrentClassName("");
            }
        } else if (profile.getInstitutionId() != null) {
            OrgInstitution school = iOrgInstitutionService.getById(profile.getInstitutionId());
            vo.setSchoolId(profile.getInstitutionId());
            vo.setSchoolName(school == null ? "" : school.getName());
        }
        List<Long> classIds = hostingContextHelper.getTeacherClassIds();
        vo.setClasses(loadClasses(classIds, profile));
        List<OrgHierarchyVo> bindDetails = new ArrayList<>();
        for (Long classId : classIds) {
            try {
                bindDetails.add(hostingOrgBindService.buildHierarchyByClassId(classId));
            } catch (BizException ignored) {
                // 跳过脏班级
            }
        }
        vo.setBindDetails(bindDetails);
        return vo;
    }

    @Override
    public List<TeacherGradeClassGroupVo> listClasses() {
        hostingContextHelper.requireTeacher();
        TeacherProfile profile = getTeacherProfile(hostingContextHelper.getCurrentUserId());
        List<ClassBriefVo> classes = loadClasses(hostingContextHelper.getTeacherClassIds(), profile);
        Map<Long, TeacherGradeClassGroupVo> grouped = new LinkedHashMap<>();
        for (ClassBriefVo clazz : classes) {
            Long gradeId = clazz.getGradeId() == null ? 0L : clazz.getGradeId();
            TeacherGradeClassGroupVo group = grouped.computeIfAbsent(gradeId, key -> {
                TeacherGradeClassGroupVo vo = new TeacherGradeClassGroupVo();
                vo.setGradeId(clazz.getGradeId());
                vo.setGradeName(StringUtils.isNotBlank(clazz.getGradeName()) ? clazz.getGradeName() : "未分年级");
                vo.setClasses(new ArrayList<>());
                return vo;
            });
            group.getClasses().add(clazz);
        }
        return grouped.values().stream()
                .sorted(Comparator.comparing(TeacherGradeClassGroupVo::getGradeId, Comparator.nullsLast(Long::compareTo)))
                .collect(Collectors.toList());
    }

    @Override
    public void switchClass(SwitchClassBo bo) {
        hostingContextHelper.requireTeacher();
        hostingContextHelper.validateTeacherClassAccess(bo.getClassId());
        Long userId = hostingContextHelper.getCurrentUserId();
        OrgClass clazz = iOrgClassService.getById(bo.getClassId());
        if (clazz == null) {
            throw new BizException("班级不存在");
        }
        UpdateWrapper<TeacherProfile> uw = new UpdateWrapper<>();
        uw.lambda()
                .eq(TeacherProfile::getUserId, userId)
                .set(TeacherProfile::getCurrentClassId, bo.getClassId())
                .set(TeacherProfile::getInstitutionId, clazz.getInstitutionId())
                .set(TeacherProfile::getCampusId, clazz.getCampusId());
        iTeacherProfileService.update(new TeacherProfile(), uw);
    }

    @Override
    public void switchCampus(SwitchCampusBo bo) {
        hostingContextHelper.requireTeacher();
        validateTeacherCampusAccess(bo.getCampusId());
        OrgCampus campus = iOrgCampusService.getById(bo.getCampusId());
        if (campus == null) {
            throw new BizException("校区不存在");
        }
        Long userId = hostingContextHelper.getCurrentUserId();
        List<Long> campusClassIds = filterClassIdsByCampus(hostingContextHelper.getTeacherClassIds(), bo.getCampusId());
        Long nextClassId = campusClassIds.isEmpty() ? null : campusClassIds.get(0);
        UpdateWrapper<TeacherProfile> uw = new UpdateWrapper<>();
        uw.lambda()
                .eq(TeacherProfile::getUserId, userId)
                .set(TeacherProfile::getCampusId, bo.getCampusId())
                .set(TeacherProfile::getInstitutionId, campus.getInstitutionId())
                .set(TeacherProfile::getCurrentClassId, nextClassId);
        iTeacherProfileService.update(new TeacherProfile(), uw);
    }

    private void validateTeacherCampusAccess(Long campusId) {
        if (campusId == null) {
            throw new BizException("校区ID不能为空");
        }
        List<Long> campusIds = resolveTeacherCampusIds(hostingContextHelper.getCurrentUserId());
        if (!campusIds.contains(campusId)) {
            throw new BizException("无权访问该校区");
        }
    }

    private List<Long> resolveTeacherCampusIds(Long teacherUserId) {
        List<Long> campusIds = iTeacherCampusService.list(new QueryWrapper<TeacherCampus>()
                        .lambda().eq(TeacherCampus::getTeacherUserId, teacherUserId))
                .stream()
                .map(TeacherCampus::getCampusId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollectionUtils.isNotEmpty(campusIds)) {
            return campusIds;
        }
        return hostingContextHelper.getTeacherClassIds(teacherUserId).stream()
                .map(classId -> {
                    OrgClass clazz = iOrgClassService.getById(classId);
                    return clazz == null ? null : clazz.getCampusId();
                })
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    private TeacherProfile ensureDefaultCurrentCampus(TeacherProfile profile) {
        if (profile == null || profile.getCampusId() != null) {
            return profile;
        }
        List<Long> campusIds = resolveTeacherCampusIds(profile.getUserId());
        if (CollectionUtils.isEmpty(campusIds)) {
            return profile;
        }
        Long campusId = campusIds.get(0);
        OrgCampus campus = iOrgCampusService.getById(campusId);
        UpdateWrapper<TeacherProfile> uw = new UpdateWrapper<>();
        uw.lambda()
                .eq(TeacherProfile::getUserId, profile.getUserId())
                .set(TeacherProfile::getCampusId, campusId);
        if (campus != null) {
            uw.lambda().set(TeacherProfile::getInstitutionId, campus.getInstitutionId());
            profile.setInstitutionId(campus.getInstitutionId());
        }
        iTeacherProfileService.update(new TeacherProfile(), uw);
        profile.setCampusId(campusId);
        return profile;
    }

    private List<Long> resolveScopedClassIds(TeacherProfile profile) {
        List<Long> classIds = hostingContextHelper.getTeacherClassIds();
        if (profile != null && profile.getCampusId() != null) {
            classIds = filterClassIdsByCampus(classIds, profile.getCampusId());
        }
        if (profile != null && profile.getCurrentClassId() != null && classIds.contains(profile.getCurrentClassId())) {
            return Collections.singletonList(profile.getCurrentClassId());
        }
        return classIds;
    }

    private List<Long> filterClassIdsByCampus(List<Long> classIds, Long campusId) {
        if (CollectionUtils.isEmpty(classIds)) {
            return new ArrayList<>();
        }
        return iOrgClassService.listByIds(classIds).stream()
                .filter(clazz -> campusId == null || Objects.equals(clazz.getCampusId(), campusId))
                .map(OrgClass::getId)
                .collect(Collectors.toList());
    }

    private void fillCurrentCampusInfo(TeacherDashboardVo vo, Long campusId) {
        if (campusId == null) {
            return;
        }
        OrgCampus campus = iOrgCampusService.getById(campusId);
        if (campus == null) {
            return;
        }
        vo.setCampusId(campus.getId());
        vo.setCampusName(campus.getName());
        if (vo.getSchoolId() == null) {
            vo.setSchoolId(campus.getInstitutionId());
            if (campus.getInstitutionId() != null) {
                OrgInstitution school = iOrgInstitutionService.getById(campus.getInstitutionId());
                vo.setSchoolName(school == null ? "" : school.getName());
            }
        }
    }

    private TeacherProfile getTeacherProfile(Long userId) {
        QueryWrapper<TeacherProfile> qw = new QueryWrapper<>();
        qw.lambda().eq(TeacherProfile::getUserId, userId).last("limit 1");
        return iTeacherProfileService.getOne(qw);
    }

    /**
     * 教师首次进入时自动选中第一个绑定班级，便于工作台按班级展示数据。
     */
    private TeacherProfile ensureDefaultCurrentClass(TeacherProfile profile) {
        if (profile == null || profile.getCurrentClassId() != null) {
            return profile;
        }
        List<Long> classIds = hostingContextHelper.getTeacherClassIds();
        if (profile != null && profile.getCampusId() != null) {
            classIds = filterClassIdsByCampus(classIds, profile.getCampusId());
        }
        if (CollectionUtils.isEmpty(classIds)) {
            return profile;
        }
        Long firstClassId = classIds.get(0);
        OrgClass clazz = iOrgClassService.getById(firstClassId);
        UpdateWrapper<TeacherProfile> uw = new UpdateWrapper<>();
        uw.lambda()
                .eq(TeacherProfile::getUserId, profile.getUserId())
                .set(TeacherProfile::getCurrentClassId, firstClassId);
        if (clazz != null) {
            uw.lambda()
                    .set(TeacherProfile::getInstitutionId, clazz.getInstitutionId())
                    .set(TeacherProfile::getCampusId, clazz.getCampusId());
            profile.setInstitutionId(clazz.getInstitutionId());
            profile.setCampusId(clazz.getCampusId());
        }
        iTeacherProfileService.update(new TeacherProfile(), uw);
        profile.setCurrentClassId(firstClassId);
        return profile;
    }

    private void fillCurrentClassInfo(TeacherDashboardVo vo, Long currentClassId) {
        if (currentClassId == null) {
            return;
        }
        try {
            OrgHierarchyVo current = hostingOrgBindService.buildHierarchyByClassId(currentClassId);
            vo.setCurrentClassId(current.getClassId());
            vo.setCurrentClassName(current.getClassName());
            vo.setSchoolId(current.getSchoolId());
            vo.setSchoolName(current.getSchoolName());
            vo.setGradeId(current.getGradeId());
            vo.setGradeName(current.getGradeName());
        } catch (BizException ex) {
            // 当前班级已删除时降级为空，避免工作台整页失败（与 bindInfo 一致）
            vo.setCurrentClassId(null);
            vo.setCurrentClassName("");
        }
    }

    private static final DateTimeFormatter CLASS_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private List<ClassBriefVo> loadClasses(List<Long> classIds, TeacherProfile profile) {
        if (CollectionUtils.isEmpty(classIds)) {
            return new ArrayList<>();
        }
        if (profile != null && profile.getCampusId() != null) {
            classIds = filterClassIdsByCampus(classIds, profile.getCampusId());
        }
        if (CollectionUtils.isEmpty(classIds)) {
            return new ArrayList<>();
        }
        Long currentClassId = profile == null ? null : profile.getCurrentClassId();
        List<OrgClass> classes = iOrgClassService.listByIds(classIds);
        Map<Long, List<String>> avatarMap = loadClassStudentAvatars(classIds);
        Map<Long, List<Long>> studentIdsByClass = loadClassStudentIdMap(classIds);
        Map<Long, Integer> checkedInByClass = countCheckedInByClass(studentIdsByClass, LocalDate.now());
        LocalDateTime now = LocalDateTime.now();
        String teacherName = profile == null ? "" : StringUtils.defaultString(profile.getName());
        return classes.stream().map(c -> {
            ClassBriefVo cv = new ClassBriefVo();
            cv.setClassId(c.getId());
            cv.setClassName(c.getName());
            cv.setSchoolId(c.getInstitutionId());
            cv.setGradeId(c.getGradeId());
            if (c.getInstitutionId() != null) {
                OrgInstitution school = iOrgInstitutionService.getById(c.getInstitutionId());
                cv.setSchoolName(school == null ? "" : school.getName());
            }
            if (c.getGradeId() != null) {
                OrgGrade grade = iOrgGradeService.getById(c.getGradeId());
                cv.setGradeName(grade == null ? c.getGrade() : grade.getName());
            } else {
                cv.setGradeName(c.getGrade());
            }
            List<Long> studentIds = studentIdsByClass.getOrDefault(c.getId(), Collections.emptyList());
            int realCount = studentIds.size();
            int checkedIn = checkedInByClass.getOrDefault(c.getId(), 0);
            cv.setStudentCount(realCount);
            cv.setCheckedInCount(checkedIn);
            cv.setStudentAvatars(avatarMap.getOrDefault(c.getId(), Collections.emptyList()));
            cv.setStatus(c.getStatus());
            cv.setCurrent(Objects.equals(currentClassId, c.getId()));
            cv.setTeacherName(teacherName);
            fillClassCardRuntime(cv, now);
            return cv;
        }).collect(Collectors.toList());
    }

    /** 工作台班级卡片：未开始 / 全员入托中 等运行态 */
    private void fillClassCardRuntime(ClassBriefVo cv, LocalDateTime now) {
        if (ClassStatus.DISABLED.getCode().equals(cv.getStatus())) {
            cv.setTheme("orange");
            cv.setStatusText("已停用");
            cv.setShowAvatars(false);
            cv.setSummaryNote("班级已停用");
            return;
        }
        Long classId = cv.getClassId();
        OrgClassSchedule schedule = hostingClassScheduleService.getSchedule(classId, now.toLocalDate());
        if (schedule != null && schedule.getClassStartTime() != null
                && hostingClassScheduleService.isBeforeClassStart(classId, now)) {
            String start = formatClassTime(schedule.getClassStartTime());
            cv.setTheme("orange");
            cv.setStatusText("未开始");
            cv.setShowAvatars(false);
            cv.setClassStartTime(start);
            cv.setSummaryNote("预计今日 " + start + " 开始课程");
            return;
        }
        if (schedule != null && schedule.getClassEndTime() != null
                && hostingClassScheduleService.isPastClassEnd(classId, now)
                && !hostingClassScheduleService.isDuringClassTime(classId, now)) {
            cv.setTheme("orange");
            cv.setStatusText("已结束");
            cv.setShowAvatars(false);
            cv.setSummaryNote("今日托管课程已结束");
            return;
        }

        int total = cv.getStudentCount() == null ? 0 : cv.getStudentCount();
        int checkedIn = cv.getCheckedInCount() == null ? 0 : cv.getCheckedInCount();
        cv.setTheme("orange");
        cv.setShowAvatars(total > 0 && CollectionUtils.isNotEmpty(cv.getStudentAvatars()));
        if (total <= 0) {
            cv.setStatusText("托管中");
            cv.setShowAvatars(false);
            cv.setSummaryNote("暂无学员");
            return;
        }
        if (checkedIn >= total) {
            cv.setStatusText("全员入托中");
            cv.setSummaryNote("等今日已全部签到");
            return;
        }
        if (checkedIn > 0) {
            cv.setStatusText("入托中");
            cv.setSummaryNote("今日已签到 " + checkedIn + "/" + total + " 人");
            return;
        }
        cv.setStatusText("待签到");
        cv.setSummaryNote("今日尚未签到");
    }

    private String formatClassTime(LocalTime time) {
        return time == null ? "" : time.format(CLASS_TIME_FORMAT);
    }

    private Map<Long, List<Long>> loadClassStudentIdMap(List<Long> classIds) {
        Map<Long, List<Long>> result = new LinkedHashMap<>();
        for (Long classId : classIds) {
            result.put(classId, new ArrayList<>());
        }
        QueryWrapper<StudentClassRelation> qw = new QueryWrapper<>();
        qw.lambda()
                .in(StudentClassRelation::getClassId, classIds)
                .eq(StudentClassRelation::getStatus, 1)
                .orderByAsc(StudentClassRelation::getId);
        for (StudentClassRelation rel : iStudentClassRelationService.list(qw)) {
            List<Long> list = result.get(rel.getClassId());
            if (list != null && rel.getStudentId() != null) {
                list.add(rel.getStudentId());
            }
        }
        return result;
    }

    private Map<Long, Integer> countCheckedInByClass(Map<Long, List<Long>> studentIdsByClass, LocalDate date) {
        Map<Long, Integer> result = new HashMap<>();
        Set<Long> allStudentIds = new HashSet<>();
        for (List<Long> ids : studentIdsByClass.values()) {
            allStudentIds.addAll(ids);
        }
        if (allStudentIds.isEmpty()) {
            for (Long classId : studentIdsByClass.keySet()) {
                result.put(classId, 0);
            }
            return result;
        }
        QueryWrapper<AttendanceRecord> qw = new QueryWrapper<>();
        qw.lambda()
                .in(AttendanceRecord::getStudentId, allStudentIds)
                .eq(AttendanceRecord::getAttendanceDate, date)
                .eq(AttendanceRecord::getStatus, AttendanceStatus.CHECKED_IN.getCode());
        Set<Long> checkedInStudents = iAttendanceRecordService.list(qw).stream()
                .map(AttendanceRecord::getStudentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        for (Map.Entry<Long, List<Long>> entry : studentIdsByClass.entrySet()) {
            int count = 0;
            for (Long studentId : entry.getValue()) {
                if (checkedInStudents.contains(studentId)) {
                    count++;
                }
            }
            result.put(entry.getKey(), count);
        }
        return result;
    }

    /** 各班学员头像（最多取前 5 个，供头像组展示） */
    private Map<Long, List<String>> loadClassStudentAvatars(List<Long> classIds) {
        Map<Long, List<String>> result = new LinkedHashMap<>();
        for (Long classId : classIds) {
            result.put(classId, new ArrayList<>());
        }
        QueryWrapper<StudentClassRelation> qw = new QueryWrapper<>();
        qw.lambda()
                .in(StudentClassRelation::getClassId, classIds)
                .eq(StudentClassRelation::getStatus, 1)
                .orderByAsc(StudentClassRelation::getId);
        List<StudentClassRelation> relations = iStudentClassRelationService.list(qw);
        if (CollectionUtils.isEmpty(relations)) {
            return result;
        }
        List<Long> studentIds = relations.stream()
                .map(StudentClassRelation::getStudentId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, String> avatarByStudent = new LinkedHashMap<>();
        if (CollectionUtils.isNotEmpty(studentIds)) {
            for (StudentProfile student : iStudentProfileService.listByIds(studentIds)) {
                avatarByStudent.put(student.getId(), HostingAvatarHelper.resolve(student.getAvatar()));
            }
        }
        for (StudentClassRelation rel : relations) {
            List<String> avatars = result.get(rel.getClassId());
            if (avatars == null || avatars.size() >= 5) {
                continue;
            }
            String avatar = avatarByStudent.get(rel.getStudentId());
            if (StringUtils.isNotBlank(avatar)) {
                avatars.add(avatar);
            }
        }
        return result;
    }

    private List<Long> getStudentIdsByClasses(List<Long> classIds) {
        if (CollectionUtils.isEmpty(classIds)) {
            return new ArrayList<>();
        }
        QueryWrapper<StudentClassRelation> qw = new QueryWrapper<>();
        qw.lambda()
                .in(StudentClassRelation::getClassId, classIds)
                .eq(StudentClassRelation::getStatus, 1);
        return iStudentClassRelationService.list(qw).stream()
                .map(StudentClassRelation::getStudentId)
                .distinct()
                .collect(Collectors.toList());
    }

    private int countAttendance(List<Long> studentIds, LocalDate date, Integer status) {
        if (CollectionUtils.isEmpty(studentIds)) {
            return 0;
        }
        QueryWrapper<AttendanceRecord> qw = new QueryWrapper<>();
        qw.lambda()
                .in(AttendanceRecord::getStudentId, studentIds)
                .eq(AttendanceRecord::getAttendanceDate, date)
                .eq(AttendanceRecord::getStatus, status);
        return (int) iAttendanceRecordService.count(qw);
    }

    private int countLeave(List<Long> studentIds) {
        if (CollectionUtils.isEmpty(studentIds)) {
            return 0;
        }
        QueryWrapper<LeaveRequest> qw = new QueryWrapper<>();
        qw.lambda()
                .in(LeaveRequest::getStudentId, studentIds)
                .eq(LeaveRequest::getStatus, LeaveStatus.PENDING.getCode());
        return (int) iLeaveRequestService.count(qw);
    }

    private int countPickup(List<Long> classIds, Integer status) {
        if (CollectionUtils.isEmpty(classIds)) {
            return 0;
        }
        QueryWrapper<PickupRequest> qw = new QueryWrapper<>();
        qw.lambda()
                .in(PickupRequest::getClassId, classIds)
                .eq(PickupRequest::getStatus, status);
        return (int) iPickupRequestService.count(qw);
    }

    private int countPendingReview(List<Long> classIds) {
        if (CollectionUtils.isEmpty(classIds)) {
            return 0;
        }
        QueryWrapper<HomeworkTask> taskQw = new QueryWrapper<>();
        taskQw.lambda().in(HomeworkTask::getClassId, classIds);
        List<Long> homeworkIds = iHomeworkTaskService.list(taskQw).stream()
                .map(HomeworkTask::getId)
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(homeworkIds)) {
            return 0;
        }
        QueryWrapper<HomeworkSubmission> qw = new QueryWrapper<>();
        qw.lambda()
                .in(HomeworkSubmission::getHomeworkId, homeworkIds)
                .eq(HomeworkSubmission::getStatus, HomeworkStatus.SUBMITTED.getCode());
        return (int) iHomeworkSubmissionService.count(qw);
    }

    private int countUnread(Long userId) {
        QueryWrapper<HostingMessageNotification> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(HostingMessageNotification::getUserId, userId)
                .eq(HostingMessageNotification::getRoleType, HostingRoleType.TEACHER.getCode())
                .eq(HostingMessageNotification::getIsRead, 0);
        return (int) iHostingMessageNotificationService.count(qw);
    }

    @Override
    public HostingSettingsVo settings() {
        hostingContextHelper.requireTeacher();
        TeacherProfile profile = getTeacherProfile(hostingContextHelper.getCurrentUserId());
        HostingSettingsVo vo = new HostingSettingsVo();
        vo.setPushEnabled(profile == null || profile.getPushEnabled() == null ? 1 : profile.getPushEnabled());
        vo.setSilentMode(profile == null || profile.getSilentMode() == null ? 0 : profile.getSilentMode());
        return vo;
    }

    @Override
    public void updateSettings(HostingSettingsUpdateBo bo) {
        hostingContextHelper.requireTeacher();
        Long userId = hostingContextHelper.getCurrentUserId();
        UpdateWrapper<TeacherProfile> uw = new UpdateWrapper<>();
        uw.lambda().eq(TeacherProfile::getUserId, userId);
        if (bo.getPushEnabled() != null) {
            uw.lambda().set(TeacherProfile::getPushEnabled, bo.getPushEnabled());
        }
        if (bo.getSilentMode() != null) {
            uw.lambda().set(TeacherProfile::getSilentMode, bo.getSilentMode());
        }
        iTeacherProfileService.update(new TeacherProfile(), uw);
    }

    @Override
    public TeacherShareInfoVo shareInfo() {
        hostingContextHelper.requireTeacher();
        Long userId = hostingContextHelper.getCurrentUserId();
        UserEntity user = userService.getById(userId);
        TeacherShareInfoVo vo = new TeacherShareInfoVo();
        vo.setTitle("托管教师端工作台");
        vo.setDesc("一站式处理考勤、接送、作业批改与家校沟通。");
        vo.setPath("/pages/login/login?inviterCode=" + (user == null ? "" : StringUtils.defaultString(user.getInvitationCode())));
        vo.setInvitationCode(user == null ? "" : StringUtils.defaultString(user.getInvitationCode()));
        vo.setLink("/pages/login/login?inviterCode=" + vo.getInvitationCode());
        vo.setQrUrl("/sqx_fast/app/invite/mpCreateQr?userId=" + userId);
        vo.setHighlights(java.util.Arrays.asList("考勤与接送联动", "作业批改一站处理", "家校消息统一沟通"));
        return vo;
    }
}
