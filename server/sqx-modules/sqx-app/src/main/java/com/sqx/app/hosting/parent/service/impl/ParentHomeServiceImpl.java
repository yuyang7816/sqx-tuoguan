package com.sqx.app.hosting.parent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.sqx.app.hosting.common.service.HostingStudentStatusService;
import com.sqx.app.hosting.contract.service.HostingContractService;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.domain.vo.HostingMessageBriefVo;
import com.sqx.app.hosting.domain.vo.MealInfoVo;
import com.sqx.app.hosting.domain.vo.NoticeBriefVo;
import com.sqx.app.hosting.domain.vo.OrgHierarchyVo;
import com.sqx.app.hosting.domain.vo.ParentHomeVo;
import com.sqx.app.hosting.domain.vo.StudentBriefVo;
import com.sqx.app.hosting.domain.vo.StudentContractVo;
import com.sqx.app.hosting.enums.BillStatus;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.app.hosting.enums.StudentStatus;
import com.sqx.app.hosting.homework.service.ParentHomeworkService;
import com.sqx.app.hosting.message.service.HostingNotificationService;
import com.sqx.app.hosting.org.service.HostingOrgBindService;
import com.sqx.app.hosting.parent.service.ParentHomeService;
import com.sqx.app.hosting.utils.HostingAvatarHelper;
import com.sqx.app.hosting.utils.HostingContextHelper;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Parent Home Service 服务实现。
 */
@Service
public class ParentHomeServiceImpl implements ParentHomeService {

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private IParentProfileService iParentProfileService;
    @Resource
    private IStudentProfileService iStudentProfileService;
    @Resource
    private IAttendanceRecordService iAttendanceRecordService;
    @Resource
    private IBillOrderService iBillOrderService;
    @Resource
    private IHostingMessageNotificationService iHostingMessageNotificationService;
    @Resource
    private INoticeAnnouncementService iNoticeAnnouncementService;
    @Resource
    private IHostingMealService iHostingMealService;
    @Resource
    private IOrgClassService iOrgClassService;
    @Resource
    private HostingStudentStatusService hostingStudentStatusService;
    @Resource
    private HostingNotificationService hostingNotificationService;
    @Resource
    private ParentHomeworkService parentHomeworkService;
    @Resource
    private HostingOrgBindService hostingOrgBindService;
    @Resource
    private HostingContractService hostingContractService;

    @Override
    public ParentHomeVo index() {
        hostingContextHelper.requireParent();
        Long userId = hostingContextHelper.getCurrentUserId();
        List<Long> studentIds = hostingContextHelper.getParentStudentIds();

        ParentHomeVo vo = new ParentHomeVo();
        ParentProfile profile = getParentProfile(userId);
        if (Objects.nonNull(profile)) {
            vo.setParentName(profile.getName());
            vo.setParentAvatar(HostingAvatarHelper.resolve(profile.getAvatar()));
        }

        List<StudentBriefVo> students = buildStudentBriefList(studentIds, userId);
        vo.setStudents(students);
        vo.setNeedBindChild(CollectionUtils.isEmpty(students));
        vo.setNeedSelectPackage(students.stream().anyMatch(s -> Boolean.TRUE.equals(s.getNeedSelectPackage())));
        if (CollectionUtils.isNotEmpty(students)) {
            vo.setDefaultStudent(students.get(0));
        }
        vo.setLatestMessage(hostingNotificationService.latest(userId, HostingRoleType.PARENT.getCode()));

        vo.setPendingBillCount(countPendingBills(userId));
        vo.setUnreadCount(countUnread(userId));
        vo.setNotices(loadNotices());
        vo.setMealInfo(loadMealInfo(studentIds));
        return vo;
    }

    private MealInfoVo loadMealInfo(List<Long> studentIds) {
        MealInfoVo mealInfo = new MealInfoVo();
        mealInfo.setTitle("今日午餐");
        mealInfo.setDesc("暂无餐食信息");
        Long institutionId = resolveInstitutionId(studentIds);
        if (institutionId == null) {
            return mealInfo;
        }
        LocalDate today = LocalDate.now();
        int hour = java.time.LocalTime.now().getHour();
        int preferredType = hour < 10 ? 1 : (hour < 15 ? 2 : 3);
        HostingMeal meal = iHostingMealService.getOne(new QueryWrapper<HostingMeal>().lambda()
                .eq(HostingMeal::getInstitutionId, institutionId)
                .eq(HostingMeal::getMealDate, today)
                .eq(HostingMeal::getMealType, preferredType)
                .orderByDesc(HostingMeal::getId)
                .last("limit 1"));
        if (meal == null) {
            meal = iHostingMealService.getOne(new QueryWrapper<HostingMeal>().lambda()
                    .eq(HostingMeal::getInstitutionId, institutionId)
                    .eq(HostingMeal::getMealDate, today)
                    .orderByAsc(HostingMeal::getMealType)
                    .orderByDesc(HostingMeal::getId)
                    .last("limit 1"));
        }
        if (meal == null) {
            return mealInfo;
        }
        String typeText = Objects.equals(meal.getMealType(), 1) ? "今日早餐"
                : Objects.equals(meal.getMealType(), 3) ? "今日晚餐" : "今日午餐";
        mealInfo.setTitle(StringUtils.defaultIfBlank(meal.getTitle(), typeText));
        mealInfo.setDesc(StringUtils.defaultIfBlank(meal.getContent(), "暂无餐食信息"));
        mealInfo.setImageUrl(StringUtils.defaultIfBlank(meal.getImage(), ""));
        return mealInfo;
    }

    private Long resolveInstitutionId(List<Long> studentIds) {
        if (CollectionUtils.isEmpty(studentIds)) {
            return null;
        }
        StudentProfile student = iStudentProfileService.getById(studentIds.get(0));
        if (student == null) {
            return null;
        }
        if (student.getInstitutionId() != null) {
            return student.getInstitutionId();
        }
        if (student.getClassId() == null) {
            return null;
        }
        OrgClass orgClass = iOrgClassService.getById(student.getClassId());
        return orgClass == null ? null : orgClass.getInstitutionId();
    }

    private ParentProfile getParentProfile(Long userId) {
        QueryWrapper<ParentProfile> qw = new QueryWrapper<>();
        qw.lambda().eq(ParentProfile::getUserId, userId).last("limit 1");
        return iParentProfileService.getOne(qw);
    }

    private List<StudentBriefVo> buildStudentBriefList(List<Long> studentIds, Long userId) {
        if (CollectionUtils.isEmpty(studentIds)) {
            return new ArrayList<>();
        }
        List<StudentProfile> profiles = iStudentProfileService.listByIds(studentIds);
        return profiles.stream().map(p -> {
            StudentBriefVo sv = new StudentBriefVo();
            BeanUtils.copyProperties(p, sv);
            sv.setStudentId(p.getId());
            if (Objects.nonNull(p.getClassId())) {
                OrgHierarchyVo orgInfo = hostingOrgBindService.buildHierarchyByClassId(p.getClassId());
                sv.setClassId(orgInfo.getClassId());
                sv.setClassName(orgInfo.getClassName());
                sv.setGradeId(orgInfo.getGradeId());
                sv.setGradeName(orgInfo.getGradeName());
                sv.setGrade(orgInfo.getGradeName());
                sv.setSchoolId(orgInfo.getSchoolId());
                sv.setSchoolName(orgInfo.getSchoolName());
                sv.setSchoolAddress(orgInfo.getSchoolAddress());
                sv.setSchoolLongitude(orgInfo.getSchoolLongitude());
                sv.setSchoolLatitude(orgInfo.getSchoolLatitude());
                sv.setSchoolPhone(orgInfo.getSchoolPhone());
            }
            StudentStatus studentStatus = hostingStudentStatusService.resolveToday(p);
            sv.setStudentStatus(studentStatus.getCode());
            sv.setStudentStatusText(studentStatus.getDesc());
            sv.setLatestMessage(hostingNotificationService.latestByStudent(
                    userId, HostingRoleType.PARENT.getCode(), p.getId()));
            sv.setPendingHomeworkCount(parentHomeworkService.countPending(p.getId()));
            fillPackageHint(sv, p.getId());
            return sv;
        }).collect(Collectors.toList());
    }

    private void fillPackageHint(StudentBriefVo sv, Long studentId) {
        StudentContractVo contract = hostingContractService.getStudentContract(studentId);
        if (contract == null) {
            sv.setNeedSelectPackage(true);
            return;
        }
        sv.setPackageName(contract.getPackageName());
        sv.setContractExpire(contract.getExpireDate());
        sv.setContractRemainingDays(contract.getRemainingDays());
        sv.setContractStatusText(contract.getStatusText());
        boolean active = Objects.equals(contract.getStatus(), 2)
                && (contract.getExpireDate() == null || !contract.getExpireDate().isBefore(LocalDate.now()));
        // 无生效合约且尚未绑定套餐 → 家长端首次选套餐开通
        sv.setNeedSelectPackage(!active && contract.getPackageId() == null);
    }

    private int countPendingBills(Long userId) {
        QueryWrapper<BillOrder> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(BillOrder::getParentUserId, userId)
                .eq(BillOrder::getStatus, BillStatus.PENDING.getCode());
        return (int) iBillOrderService.count(qw);
    }

    private int countUnread(Long userId) {
        QueryWrapper<HostingMessageNotification> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(HostingMessageNotification::getUserId, userId)
                .eq(HostingMessageNotification::getRoleType, HostingRoleType.PARENT.getCode())
                .eq(HostingMessageNotification::getIsRead, 0);
        return (int) iHostingMessageNotificationService.count(qw);
    }

    private List<NoticeBriefVo> loadNotices() {
        QueryWrapper<NoticeAnnouncement> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(NoticeAnnouncement::getStatus, 1)
                .orderByDesc(NoticeAnnouncement::getPublishTime)
                .last("limit 5");
        List<NoticeAnnouncement> list = iNoticeAnnouncementService.list(qw);
        List<NoticeBriefVo> result = new ArrayList<>();
        for (NoticeAnnouncement n : list) {
            NoticeBriefVo nv = new NoticeBriefVo();
            BeanUtils.copyProperties(n, nv);
            result.add(nv);
        }
        return result;
    }
}
