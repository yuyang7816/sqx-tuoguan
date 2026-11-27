package com.sqx.app.hosting.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sqx.app.base.user.db.service.IUserService;
import com.sqx.app.base.user.domain.entity.UserEntity;
import com.sqx.app.hosting.admin.domain.bo.AdminEduDeleteBo;
import com.sqx.app.hosting.admin.domain.bo.AdminEduPageBo;
import com.sqx.app.hosting.admin.domain.bo.AdminEduSaveBo;
import com.sqx.app.hosting.admin.domain.bo.AdminInfoBo;
import com.sqx.app.hosting.admin.domain.vo.AdminPageVo;
import com.sqx.app.hosting.admin.service.AdminHostingEduService;
import com.sqx.app.hosting.admin.service.AdminHostingOrgService;
import com.sqx.app.hosting.org.service.HostingOrgBindService;
import com.sqx.app.hosting.utils.HomeworkAttachmentUtil;
import com.sqx.app.hosting.utils.HostingStudentNoHelper;
import com.sqx.app.hosting.utils.HostingPhoneHelper;
import com.sqx.app.hosting.utils.PickupPhotoHelper;
import com.sqx.app.hosting.admin.utils.AdminHostingConvertHelper;
import com.sqx.app.hosting.admin.utils.AdminHostingPermissionHelper;
import com.sqx.app.hosting.auth.service.HostingAccountService;
import com.sqx.app.hosting.common.service.HostingAttendanceBizService;
import com.sqx.app.hosting.common.service.HostingAttendanceEventService;
import com.sqx.app.hosting.common.service.HostingClassScheduleService;
import com.sqx.app.hosting.contract.service.HostingContractService;
import com.sqx.app.hosting.domain.vo.ClassScheduleVo;
import com.sqx.app.hosting.domain.vo.ClassTeacherBriefVo;
import com.sqx.app.hosting.enums.*;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.message.service.HostingNotificationService;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.core.utils.GenUtil;
import com.sqx.common.mybatis.utils.PageUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;



/**
 * 管理端托管教育业务服务实现。
 * 通过 eduKey / childKey 路由学校、教师、班级、学员、订单等子模块的 CRUD 与详情查询。
 */
@Service
public class AdminHostingEduServiceImpl implements AdminHostingEduService {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    /** 新增家长时已选套餐、尚未绑定学员的待关联账单 */
    private static final String FEE_TYPE_FIRST_PENDING = "首次缴费待绑定";

    @Resource
    private IOrgInstitutionService orgInstitutionService;
    @Resource
    private ITeacherProfileService teacherProfileService;
    @Resource
    private IOrgClassService orgClassService;
    @Resource
    private IStudentProfileService studentProfileService;
    @Resource
    private IParentProfileService parentProfileService;
    @Resource
    private IAttendanceRecordService attendanceRecordService;
    @Resource
    private IPickupRequestService pickupRequestService;
    @Resource
    private IPickupVerifyRecordService pickupVerifyRecordService;
    @Resource
    private IHomeworkTaskService homeworkTaskService;
    @Resource
    private IHomeworkSubmissionService homeworkSubmissionService;
    @Resource
    private IHomeworkSubmissionFileService homeworkSubmissionFileService;
    @Resource
    private IWrongQuestionService wrongQuestionService;
    @Resource
    private IWrongQuestionStudentService wrongQuestionStudentService;
    @Resource
    private IHostingGroupService hostingGroupService;
    @Resource
    private IHostingGroupMemberService hostingGroupMemberService;
    @Resource
    private IHostingGroupMessageService hostingGroupMessageService;
    @Resource
    private IHostingConfigService hostingConfigService;
    @Resource
    private IServiceProjectService serviceProjectService;
    @Resource
    private IHostingMealService hostingMealService;
    @Resource
    private INoticeAnnouncementService noticeAnnouncementService;
    @Resource
    private IBillOrderService billOrderService;
    @Resource
    private IBillItemService billItemService;
    @Resource
    private ITeacherClassRelationService teacherClassRelationService;
    @Resource
    private IStudentParentRelationService studentParentRelationService;
    @Resource
    private IStudentGuardianService studentGuardianService;
    @Resource
    private IStudentContractService studentContractService;
    @Resource
    private IHostingUserRoleService hostingUserRoleService;
    @Resource
    private IUserService userService;
    @Resource
    private HostingAccountService hostingAccountService;
    @Resource
    private HostingContractService hostingContractService;
    @Resource
    private AdminHostingPermissionHelper adminHostingPermissionHelper;
    @Resource
    private IOrgCampusService orgCampusService;
    @Resource
    private IStudentClassRelationService studentClassRelationService;
    @Resource
    private IOrgGradeService orgGradeService;
    @Resource
    private HostingOrgBindService hostingOrgBindService;
    @Resource
    private AdminHostingOrgService adminHostingOrgService;
    @Resource
    private HostingStudentNoHelper hostingStudentNoHelper;
    @Resource
    private HostingClassScheduleService hostingClassScheduleService;
    @Resource
    private HostingAttendanceBizService hostingAttendanceBizService;
    @Resource
    private HostingAttendanceEventService hostingAttendanceEventService;
    @Resource
    private ILeaveRequestService leaveRequestService;
    @Resource
    private ILeaveApprovalLogService leaveApprovalLogService;
    @Resource
    private HostingNotificationService hostingNotificationService;
    @Resource
    private IPaymentOrderService paymentOrderService;

        /**
     * 分页查询，按 eduKey 路由子模块
     */
public AdminPageVo page(AdminEduPageBo bo) {
        requireModule(bo.getModule());
        if (StringUtils.isNotBlank(bo.getChildModule())) {
            return pageChild(bo);
        }
        switch (bo.getModule()) {
            case "schools":
                return pageSchools(bo);
            case "teachers":
                return pageTeachers(bo);
            case "classes":
                return pageClasses(bo);
            case "grades":
                return pageGrades(bo);
            case "students":
                return pageStudents(bo);
            case "parents":
                return pageParents(bo);
            case "attendance":
                return pageAttendance(bo);
            case "transfers":
                return pageTransfers(bo);
            case "leaves":
                return pageLeaves(bo);
            case "homework":
                return pageHomework(bo);
            case "mistakes":
                return pageMistakes(bo);
            case "groups":
                return pageGroups(bo);
            case "configs":
                return pageConfigs(bo);
            case "services":
                return pageServices(bo);
            case "orders":
                return pageOrders(bo);
            default:
                throw new BizException("不支持的模块: " + bo.getModule());
        }
    }

        /**
     * 新增，按 eduKey 路由子模块
     */
    @Transactional(rollbackFor = Exception.class)
public void save(AdminEduSaveBo bo) {
        requireModule(bo.getModule());
        Map<String, Object> data = requireData(bo.getData());
        switch (bo.getModule()) {
            case "schools":
                saveSchool(data);
                break;
            case "teachers":
                saveTeacher(data);
                break;
            case "classes":
                saveClass(data);
                break;
            case "grades":
                saveGrade(data);
                break;
            case "students":
                saveStudent(data);
                break;
            case "children":
                saveParentChild(data);
                break;
            case "parents":
                saveParent(data);
                break;
            case "homework":
                saveHomework(data);
                break;
            case "mistakes":
                saveMistake(data);
                break;
            case "groups":
                saveGroup(data);
                break;
            case "configs":
                saveConfig(data);
                break;
            case "services":
                saveService(data);
                break;
            case "notices":
                saveNotice(data);
                break;
            case "meals":
                saveMeal(data);
                break;
            default:
                throw new BizException("模块不支持新增: " + bo.getModule());
        }
    }

        /**
     * 更新，按 eduKey 路由子模块
     */
public void update(AdminEduSaveBo bo) {
        requireModule(bo.getModule());
        Map<String, Object> data = requireData(bo.getData());
        Long id = getLong(data, "id");
        if (id == null) {
            throw new BizException("id不能为空");
        }
        switch (bo.getModule()) {
            case "schools":
                updateSchool(id, data);
                break;
            case "teachers":
                updateTeacher(id, data);
                break;
            case "classes":
                updateClass(id, data);
                break;
            case "grades":
                updateGrade(id, data);
                break;
            case "students":
                updateStudent(id, data);
                break;
            case "children":
                updateStudent(id, data);
                break;
            case "parents":
                updateParent(id, data);
                break;
            case "homework":
                updateHomework(id, data);
                break;
            case "mistakes":
                updateMistake(id, data);
                break;
            case "attendance":
                updateAttendance(id, data);
                break;
            case "transfers":
                updateTransfer(id, data);
                break;
            case "leaves":
                updateLeave(id, data);
                break;
            case "groups":
                updateGroup(id, data);
                break;
            case "configs":
                updateConfig(id, data);
                break;
            case "services":
                updateService(id, data);
                break;
            case "orders":
                updateOrder(id, data);
                break;
            case "notices":
                updateNotice(id, data);
                break;
            case "meals":
                updateMeal(id, data);
                break;
            default:
                throw new BizException("模块不支持更新: " + bo.getModule());
        }
    }

        /**
     * 删除，按 eduKey 路由子模块
     */
public void delete(AdminEduDeleteBo bo) {
        requireModule(bo.getModule());
        if (bo.getId() == null) {
            throw new BizException("id不能为空");
        }
        switch (bo.getModule()) {
            case "schools":
                orgInstitutionService.removeById(bo.getId());
                break;
            case "teachers":
                teacherProfileService.removeById(bo.getId());
                break;
            case "classes":
                orgClassService.removeById(bo.getId());
                break;
            case "grades":
                adminHostingOrgService.deleteGrade(bo.getId());
                break;
            case "students":
                studentProfileService.removeById(bo.getId());
                break;
            case "children":
                studentProfileService.removeById(bo.getId());
                break;
            case "parents":
                parentProfileService.removeById(bo.getId());
                break;
            case "homework":
                homeworkTaskService.removeById(bo.getId());
                break;
            case "mistakes":
                wrongQuestionService.removeById(bo.getId());
                break;
            case "groups":
                hostingGroupService.removeById(bo.getId());
                break;
            case "configs":
                hostingConfigService.removeById(bo.getId());
                break;
            case "services":
                serviceProjectService.removeById(bo.getId());
                break;
            case "notices":
                noticeAnnouncementService.removeById(bo.getId());
                break;
            case "meals":
                hostingMealService.removeById(bo.getId());
                break;
            default:
                throw new BizException("模块不支持删除: " + bo.getModule());
        }
    }

        /**
     * 详情查询，按 eduKey 路由子模块
     */
public Map<String, Object> info(AdminInfoBo bo) {
        requireModule(bo.getModule());
        switch (bo.getModule()) {
            case "schools":
                return toSchoolRow(orgInstitutionService.getById(bo.getId()));
            case "teachers":
                return toTeacherRow(teacherProfileService.getById(bo.getId()));
            case "classes":
                return toClassRow(orgClassService.getById(bo.getId()));
            case "grades":
                return toGradeRow(orgGradeService.getById(bo.getId()));
            case "students":
                return toStudentRow(studentProfileService.getById(bo.getId()));
            case "parents":
                return toParentRow(parentProfileService.getById(bo.getId()));
            case "homework":
                return toHomeworkRow(homeworkTaskService.getById(bo.getId()));
            case "mistakes":
                return toMistakeRow(wrongQuestionService.getById(bo.getId()));
            case "groups":
                return toGroupRow(hostingGroupService.getById(bo.getId()));
            case "configs":
                return toConfigRow(hostingConfigService.getById(bo.getId()));
            case "services":
                return toServiceRow(serviceProjectService.getById(bo.getId()));
            case "orders":
                return toOrderRow(billOrderService.getById(bo.getId()));
            case "notices": {
                NoticeAnnouncement notice = noticeAnnouncementService.getById(bo.getId());
                if (notice == null) {
                    throw new BizException("通知不存在");
                }
                String schoolName = null;
                if (notice.getInstitutionId() != null) {
                    OrgInstitution school = orgInstitutionService.getById(notice.getInstitutionId());
                    schoolName = school == null ? null : school.getName();
                }
                return toNoticeRow(notice, schoolName);
            }
            case "meals": {
                HostingMeal meal = hostingMealService.getById(bo.getId());
                if (meal == null) {
                    throw new BizException("餐品不存在");
                }
                String schoolName = null;
                if (meal.getInstitutionId() != null) {
                    OrgInstitution school = orgInstitutionService.getById(meal.getInstitutionId());
                    schoolName = school == null ? null : school.getName();
                }
                return toMealRow(meal, schoolName);
            }
            default:
                throw new BizException("模块不支持详情: " + bo.getModule());
        }
    }

        /**
     * 子模块分页入口，按 childKey 分发
     */
private AdminPageVo pageChild(AdminEduPageBo bo) {
        String parent = bo.getModule();
        String child = bo.getChildModule();
        if ("schools".equals(parent)) {
            Long institutionId = resolveInstitutionId(bo);
            if ("services".equals(child)) {
                return pageServiceProjects(bo, institutionId);
            }
            if ("orders".equals(child)) {
                return pageSchoolOrders(bo, institutionId);
            }
            if ("teachers".equals(child)) {
                return pageSchoolTeachers(bo, institutionId);
            }
            if ("notices".equals(child)) {
                return pageNotices(bo, institutionId);
            }
            if ("meals".equals(child)) {
                return pageMeals(bo, institutionId);
            }
            if ("grades".equals(child)) {
                bo.setInstitutionId(institutionId);
                return pageGrades(bo);
            }
        }
        if ("grades".equals(parent) && "classes".equals(child)) {
            Long gradeId = bo.getGradeId() != null ? bo.getGradeId() : bo.getParentId();
            bo.setGradeId(gradeId);
            return pageClasses(bo);
        }
        if ("teachers".equals(parent)) {
            TeacherProfile teacher = resolveTeacher(bo);
            if ("classes".equals(child)) {
                return pageTeacherClasses(bo, teacher);
            }
            if ("students".equals(child)) {
                return pageTeacherStudents(bo, teacher);
            }
        }
        if ("classes".equals(parent) && "students".equals(child)) {
            return pageClassStudents(bo, resolveClassId(bo));
        }
        if ("students".equals(parent)) {
            StudentProfile student = resolveStudent(bo);
            if ("homework".equals(child)) {
                return pageStudentHomework(bo, student);
            }
            if ("attendance".equals(child)) {
                return pageStudentAttendance(bo, student);
            }
        }
        if ("parents".equals(parent)) {
            ParentProfile parentProfile = resolveParent(bo);
            if ("children".equals(child)) {
                return pageParentChildren(bo, parentProfile);
            }
            if ("payments".equals(child)) {
                return pageParentPayments(bo, parentProfile);
            }
        }
        if ("homework".equals(parent)) {
            Long homeworkId = bo.getHomeworkId() != null ? bo.getHomeworkId() : bo.getParentId();
            if ("submitted".equals(child)) {
                return pageHomeworkSubmitted(bo, homeworkId);
            }
            if ("pending".equals(child)) {
                return pageHomeworkPending(bo, homeworkId);
            }
        }
        if ("mistakes".equals(parent) && "students".equals(child)) {
            return pageMistakeStudents(bo, bo.getMistakeId());
        }
        if ("groups".equals(parent)) {
            if ("members".equals(child)) {
                return pageGroupMembers(bo);
            }
            if ("messages".equals(child)) {
                return pageGroupMessages(bo);
            }
        }
        throw new BizException("不支持的子模块: " + parent + "/" + child);
    }

        /**
     * 学校分页列表
     */
private AdminPageVo pageSchools(AdminEduPageBo bo) {
        LambdaQueryWrapper<OrgInstitution> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.isNotBlank(bo.getSchoolName()), OrgInstitution::getName, bo.getSchoolName());
        if (bo.getStatus() != null) {
            wrapper.eq(OrgInstitution::getStatus, AdminHostingConvertHelper.toAdminStatus(bo.getStatus()));
        }
        applyTimeRange(wrapper, OrgInstitution::getCreateTime, bo.getStartTime(), bo.getEndTime());
        wrapper.orderByDesc(OrgInstitution::getId);
        return toPageVo(orgInstitutionService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper), this::toSchoolRow);
    }

        /**
     * 教师分页列表
     */
private AdminPageVo pageTeachers(AdminEduPageBo bo) {
        List<TeacherProfile> teachers = filterTeachers(bo);
        return manualPage(bo, teachers.stream().map(this::toTeacherRow).collect(Collectors.toList()));
    }

        /**
     * 班级分页列表
     */
private AdminPageVo pageClasses(AdminEduPageBo bo) {
        List<OrgClass> classes = filterClasses(bo);
        return manualPage(bo, classes.stream().map(this::toClassRow).collect(Collectors.toList()));
    }

        /**
     * 年级分页列表
     */
private AdminPageVo pageGrades(AdminEduPageBo bo) {
        LambdaQueryWrapper<OrgGrade> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(bo.getInstitutionId() != null, OrgGrade::getInstitutionId, bo.getInstitutionId());
        if (StringUtils.isNotBlank(bo.getSchoolName())) {
            List<Long> ids = institutionIdsByName(bo.getSchoolName());
            wrapper.in(!ids.isEmpty(), OrgGrade::getInstitutionId, ids);
        }
        wrapper.like(StringUtils.isNotBlank(bo.getKeyword()), OrgGrade::getName, bo.getKeyword());
        if (bo.getStatus() != null) {
            wrapper.eq(OrgGrade::getStatus, AdminHostingConvertHelper.toAdminStatus(bo.getStatus()));
        }
        wrapper.orderByAsc(OrgGrade::getSortNo).orderByDesc(OrgGrade::getId);
        List<OrgGrade> grades = orgGradeService.list(wrapper);
        List<Long> managedCampus = adminHostingPermissionHelper.getManagedCampusIds();
        if (!adminHostingPermissionHelper.isSuperAdmin() && !managedCampus.isEmpty()) {
            grades = grades.stream()
                    .filter(g -> managedCampus.contains(g.getCampusId()))
                    .collect(Collectors.toList());
        }
        return manualPage(bo, grades.stream().map(this::toGradeRow).collect(Collectors.toList()));
    }

        /**
     * 学员分页列表
     */
private AdminPageVo pageStudents(AdminEduPageBo bo) {
        List<StudentProfile> students = filterStudents(bo);
        return manualPage(bo, students.stream().map(this::toStudentRow).collect(Collectors.toList()));
    }

        /**
     * 家长分页列表
     */
private AdminPageVo pageParents(AdminEduPageBo bo) {
        LambdaQueryWrapper<ParentProfile> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.isNotBlank(bo.getParentName()), ParentProfile::getName, bo.getParentName());
        wrapper.like(StringUtils.isNotBlank(bo.getPhone()), ParentProfile::getPhone, bo.getPhone());
        applyTimeRange(wrapper, ParentProfile::getCreateTime, bo.getStartTime(), bo.getEndTime());
        wrapper.orderByDesc(ParentProfile::getId);
        return toPageVo(parentProfileService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper), this::toParentRow);
    }

        /**
     * 考勤记录分页列表
     */
private AdminPageVo pageAttendance(AdminEduPageBo bo) {
        List<AttendanceRecord> records = attendanceRecordService.list(buildAttendanceWrapper(bo));
        List<Map<String, Object>> rows = records.stream().map(this::toAttendanceRow).collect(Collectors.toList());
        return manualPage(bo, rows);
    }

        /**
     * 接送/转场记录分页列表
     */
private AdminPageVo pageTransfers(AdminEduPageBo bo) {
        LambdaQueryWrapper<PickupRequest> wrapper = new LambdaQueryWrapper<>();
        applyTimeRange(wrapper, PickupRequest::getRequestTime, bo.getStartTime(), bo.getEndTime());
        wrapper.orderByDesc(PickupRequest::getId);
        IPage<PickupRequest> page = pickupRequestService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper);
        List<Map<String, Object>> rows = page.getRecords().stream().map(this::toTransferRow).collect(Collectors.toList());
        return buildPageVo(rows, page.getTotal());
    }

        /**
     * 请假申请分页列表
     */
private AdminPageVo pageLeaves(AdminEduPageBo bo) {
        LambdaQueryWrapper<LeaveRequest> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(bo.getStatus() != null, LeaveRequest::getStatus, bo.getStatus());
        wrapper.eq(bo.getStudentId() != null, LeaveRequest::getStudentId, bo.getStudentId());
        if (StringUtils.isNotBlank(bo.getStudentName())) {
            List<Long> studentIds = studentProfileService.list(new LambdaQueryWrapper<StudentProfile>()
                            .like(StudentProfile::getName, bo.getStudentName()))
                    .stream().map(StudentProfile::getId).collect(Collectors.toList());
            if (studentIds.isEmpty()) {
                wrapper.eq(LeaveRequest::getId, -1L);
            } else {
                wrapper.in(LeaveRequest::getStudentId, studentIds);
            }
        }
        if (StringUtils.isNotBlank(bo.getClassName())) {
            OrgClass clazz = resolveClassByName(bo.getClassName());
            if (clazz == null) {
                wrapper.eq(LeaveRequest::getId, -1L);
            } else {
                List<Long> studentIds = studentProfileService.list(new LambdaQueryWrapper<StudentProfile>()
                                .eq(StudentProfile::getClassId, clazz.getId()))
                        .stream().map(StudentProfile::getId).collect(Collectors.toList());
                if (studentIds.isEmpty()) {
                    wrapper.eq(LeaveRequest::getId, -1L);
                } else {
                    wrapper.in(LeaveRequest::getStudentId, studentIds);
                }
            }
        }
        applyTimeRange(wrapper, LeaveRequest::getCreateTime, bo.getStartTime(), bo.getEndTime());
        wrapper.orderByDesc(LeaveRequest::getId);
        return toPageVo(leaveRequestService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper), this::toLeaveRow);
    }

        /**
     * 作业任务分页列表
     */
private AdminPageVo pageHomework(AdminEduPageBo bo) {
        List<HomeworkTask> tasks = filterHomework(bo);
        return manualPage(bo, tasks.stream().map(this::toHomeworkRow).collect(Collectors.toList()));
    }

        /**
     * 错题本分页列表
     */
private AdminPageVo pageMistakes(AdminEduPageBo bo) {
        LambdaQueryWrapper<WrongQuestion> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StringUtils.isNotBlank(bo.getSubject()), WrongQuestion::getSubject, bo.getSubject());
        wrapper.eq(StringUtils.isNotBlank(bo.getGrade()), WrongQuestion::getGrade, bo.getGrade());
        wrapper.eq(StringUtils.isNotBlank(bo.getKnowledgePoint()), WrongQuestion::getKnowledgePoint, bo.getKnowledgePoint());
        wrapper.eq(StringUtils.isNotBlank(bo.getQuestionType()), WrongQuestion::getQuestionType, bo.getQuestionType());
        wrapper.like(StringUtils.isNotBlank(bo.getQuestionTitle()), WrongQuestion::getTitle, bo.getQuestionTitle());
        applyTimeRange(wrapper, WrongQuestion::getCreateTime, bo.getStartTime(), bo.getEndTime());
        wrapper.orderByDesc(WrongQuestion::getId);
        return toPageVo(wrongQuestionService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper), this::toMistakeRow);
    }

        /**
     * 托管群分页列表
     */
private AdminPageVo pageGroups(AdminEduPageBo bo) {
        LambdaQueryWrapper<HostingGroup> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.isNotBlank(bo.getKeyword())) {
            wrapper.and(w -> w.like(HostingGroup::getGroupName, bo.getKeyword())
                    .or().like(HostingGroup::getOwnerName, bo.getKeyword()));
        }
        wrapper.like(StringUtils.isNotBlank(bo.getGroupNo()), HostingGroup::getGroupNo, bo.getGroupNo());
        if (bo.getStatus() != null) {
            wrapper.eq(HostingGroup::getStatus, bo.getStatus());
        }
        wrapper.orderByDesc(HostingGroup::getId);
        return toPageVo(hostingGroupService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper), this::toGroupRow);
    }

        /**
     * 托管配置分页列表
     */
private AdminPageVo pageConfigs(AdminEduPageBo bo) {
        LambdaQueryWrapper<HostingConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StringUtils.isNotBlank(bo.getConfigType()), HostingConfig::getConfigType, bo.getConfigType());
        wrapper.like(StringUtils.isNotBlank(bo.getKeyword()), HostingConfig::getConfigName, bo.getKeyword());
        wrapper.orderByAsc(HostingConfig::getSortNo).orderByDesc(HostingConfig::getId);
        return toPageVo(hostingConfigService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper), this::toConfigRow);
    }

        /**
     * 服务项目分页列表
     */
private AdminPageVo pageServices(AdminEduPageBo bo) {
        LambdaQueryWrapper<ServiceProject> wrapper = new LambdaQueryWrapper<>();
        Long institutionId = bo.getInstitutionId() != null ? bo.getInstitutionId() : bo.getSchoolId();
        if (institutionId != null) {
            wrapper.eq(ServiceProject::getInstitutionId, institutionId);
        } else if (StringUtils.isNotBlank(bo.getSchoolName())) {
            List<Long> ids = institutionIdsByName(bo.getSchoolName());
            if (ids.isEmpty()) {
                return emptyPage();
            }
            wrapper.in(ServiceProject::getInstitutionId, ids);
        }
        wrapper.like(StringUtils.isNotBlank(bo.getProjectName()), ServiceProject::getProjectName, bo.getProjectName());
        if (bo.getStatus() != null) {
            wrapper.eq(ServiceProject::getStatus, bo.getStatus());
        }
        wrapper.orderByDesc(ServiceProject::getId);
        return toPageVo(serviceProjectService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper), this::toServiceRow);
    }

        /**
     * 账单订单分页列表
     */
private AdminPageVo pageOrders(AdminEduPageBo bo) {
        LambdaQueryWrapper<BillOrder> wrapper = buildBillOrderWrapper(bo, null);
        return toPageVo(billOrderService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper), this::toOrderRow);
    }

        /**
     * 学校下服务项目分页
     */
private AdminPageVo pageServiceProjects(AdminEduPageBo bo, Long institutionId) {
        LambdaQueryWrapper<ServiceProject> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ServiceProject::getInstitutionId, institutionId);
        wrapper.like(StringUtils.isNotBlank(bo.getProjectName()), ServiceProject::getProjectName, bo.getProjectName());
        wrapper.orderByDesc(ServiceProject::getId);
        return toPageVo(serviceProjectService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper), this::toServiceRow);
    }

        /**
     * 学校下订单分页
     */
private AdminPageVo pageSchoolOrders(AdminEduPageBo bo, Long institutionId) {
        LambdaQueryWrapper<BillOrder> wrapper = buildBillOrderWrapper(bo, institutionId);
        return toPageVo(billOrderService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper), this::toOrderRow);
    }

        /**
     * 学校下教师分页
     */
private AdminPageVo pageSchoolTeachers(AdminEduPageBo bo, Long institutionId) {
        AdminEduPageBo query = copyBo(bo);
        query.setInstitutionId(institutionId);
        return pageTeachers(query);
    }

        /**
     * 学校公告分页
     */
private AdminPageVo pageNotices(AdminEduPageBo bo, Long institutionId) {
        LambdaQueryWrapper<NoticeAnnouncement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(NoticeAnnouncement::getInstitutionId, institutionId);
        wrapper.orderByDesc(NoticeAnnouncement::getId);
        return toPageVo(noticeAnnouncementService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper), n -> toNoticeRow(n, institutionName(institutionId)));
    }

        /**
     * 学校餐食分页
     */
private AdminPageVo pageMeals(AdminEduPageBo bo, Long institutionId) {
        LambdaQueryWrapper<HostingMeal> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(HostingMeal::getInstitutionId, institutionId);
        wrapper.orderByDesc(HostingMeal::getMealDate)
                .orderByAsc(HostingMeal::getMealType)
                .orderByDesc(HostingMeal::getId);
        return toPageVo(hostingMealService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper), m -> toMealRow(m, institutionName(institutionId)));
    }

        /**
     * 教师关联班级分页
     */
private AdminPageVo pageTeacherClasses(AdminEduPageBo bo, TeacherProfile teacher) {
        List<Long> classIds = classIdsByTeacherUserId(teacher.getUserId());
        if (classIds.isEmpty()) {
            return emptyPage();
        }
        List<OrgClass> classes = orgClassService.listByIds(classIds);
        return manualPage(bo, classes.stream().map(c -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", c.getId());
            row.put("className", c.getName());
            row.put("createdAt", AdminHostingConvertHelper.formatDateTime(c.getCreateTime()));
            return row;
        }).collect(Collectors.toList()));
    }

        /**
     * 教师关联学员分页
     */
private AdminPageVo pageTeacherStudents(AdminEduPageBo bo, TeacherProfile teacher) {
        List<Long> classIds = classIdsByTeacherUserId(teacher.getUserId());
        if (classIds.isEmpty()) {
            return emptyPage();
        }
        LambdaQueryWrapper<StudentProfile> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(StudentProfile::getClassId, classIds);
        wrapper.like(StringUtils.isNotBlank(bo.getStudentName()), StudentProfile::getName, bo.getStudentName());
        wrapper.orderByDesc(StudentProfile::getId);
        List<StudentProfile> students = studentProfileService.list(wrapper);
        return manualPage(bo, students.stream().map(this::toStudentRow).collect(Collectors.toList()));
    }

        /**
     * 班级学员分页
     */
private AdminPageVo pageClassStudents(AdminEduPageBo bo, Long classId) {
        LambdaQueryWrapper<StudentProfile> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StudentProfile::getClassId, classId);
        wrapper.like(StringUtils.isNotBlank(bo.getStudentName()), StudentProfile::getName, bo.getStudentName());
        wrapper.orderByDesc(StudentProfile::getId);
        List<StudentProfile> students = studentProfileService.list(wrapper);
        return manualPage(bo, students.stream().map(this::toStudentRow).collect(Collectors.toList()));
    }

        /**
     * 学员作业分页
     */
private AdminPageVo pageStudentHomework(AdminEduPageBo bo, StudentProfile student) {
        AdminEduPageBo query = copyBo(bo);
        query.setClassId(student.getClassId());
        return pageHomework(query);
    }

        /**
     * 学员考勤分页
     */
private AdminPageVo pageStudentAttendance(AdminEduPageBo bo, StudentProfile student) {
        AdminEduPageBo query = copyBo(bo);
        query.setStudentId(student.getId());
        return pageAttendance(query);
    }

        /**
     * 家长关联学员分页
     */
private AdminPageVo pageParentChildren(AdminEduPageBo bo, ParentProfile parent) {
        List<Long> studentIds = childrenBriefByParent(parent).stream()
                .map(item -> {
                    Object raw = item.get("studentId");
                    if (raw instanceof Number) {
                        return ((Number) raw).longValue();
                    }
                    return null;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (studentIds.isEmpty()) {
            return emptyPage();
        }
        List<StudentProfile> students = studentProfileService.listByIds(studentIds);
        List<Map<String, Object>> rows = students.stream().map(this::toStudentRow).collect(Collectors.toList());
        if (StringUtils.isNotBlank(bo.getStudentName())) {
            rows = rows.stream()
                    .filter(row -> StringUtils.contains(String.valueOf(row.getOrDefault("studentName", "")), bo.getStudentName()))
                    .collect(Collectors.toList());
        }
        return manualPage(bo, rows);
    }

        /**
     * 家长缴费记录分页
     */
private AdminPageVo pageParentPayments(AdminEduPageBo bo, ParentProfile parent) {
        LambdaQueryWrapper<BillOrder> wrapper = buildBillOrderWrapper(bo, null);
        wrapper.eq(BillOrder::getParentUserId, parent.getUserId());
        return toPageVo(billOrderService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper), this::toOrderRow);
    }

        /**
     * 已提交作业分页
     */
private AdminPageVo pageHomeworkSubmitted(AdminEduPageBo bo, Long homeworkId) {
        LambdaQueryWrapper<HomeworkSubmission> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(homeworkId != null, HomeworkSubmission::getHomeworkId, homeworkId);
        wrapper.orderByDesc(HomeworkSubmission::getId);
        IPage<HomeworkSubmission> page = homeworkSubmissionService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper);
        List<Map<String, Object>> rows = page.getRecords().stream().map(this::toHomeworkSubmittedRow).collect(Collectors.toList());
        return buildPageVo(rows, page.getTotal());
    }

        /**
     * 待提交作业分页
     */
private AdminPageVo pageHomeworkPending(AdminEduPageBo bo, Long homeworkId) {
        HomeworkTask task = homeworkTaskService.getById(homeworkId);
        if (task == null) {
            return emptyPage();
        }
        List<StudentProfile> students = studentProfileService.list(new LambdaQueryWrapper<StudentProfile>()
                .eq(StudentProfile::getClassId, task.getClassId()));
        Set<Long> submittedStudentIds = homeworkSubmissionService.list(new LambdaQueryWrapper<HomeworkSubmission>()
                        .eq(HomeworkSubmission::getHomeworkId, homeworkId))
                .stream().map(HomeworkSubmission::getStudentId).collect(Collectors.toSet());
        List<Map<String, Object>> rows = students.stream()
                .filter(s -> !submittedStudentIds.contains(s.getId()))
                .filter(s -> StringUtils.isBlank(bo.getStudentName()) || StringUtils.contains(s.getName(), bo.getStudentName()))
                .map(s -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", s.getId());
                    row.put("studentId", s.getId());
                    row.put("homeworkId", homeworkId);
                    row.put("studentName", s.getName());
                    row.put("avatar", s.getAvatar());
                    return row;
                }).collect(Collectors.toList());
        return manualPage(bo, rows);
    }

        /**
     * 错题关联学员分页
     */
private AdminPageVo pageMistakeStudents(AdminEduPageBo bo, Long mistakeId) {
        LambdaQueryWrapper<WrongQuestionStudent> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(mistakeId != null, WrongQuestionStudent::getWrongQuestionId, mistakeId);
        IPage<WrongQuestionStudent> page = wrongQuestionStudentService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper);
        List<Map<String, Object>> rows = page.getRecords().stream().map(item -> {
            StudentProfile student = studentProfileService.getById(item.getStudentId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", item.getId());
            row.put("mistakeId", item.getWrongQuestionId());
            row.put("studentId", item.getStudentId());
            row.put("studentName", student == null ? "" : student.getName());
            row.put("correctStatus", item.getCorrectStatus());
            row.put("correctStatusText", resolveCorrectStatusText(item.getCorrectStatus()));
            row.put("retryCount", item.getRetryCount() == null ? 0 : item.getRetryCount());
            String correctImageUrls = StringUtils.defaultString(item.getCorrectImageUrls());
            row.put("answerType", StringUtils.isNotBlank(correctImageUrls) ? "订正图片" : "未提交");
            row.put("audioUrl", "");
            row.put("videoUrl", "");
            row.put("imageUrls", correctImageUrls);
            row.put("imageUrl", firstUrl(correctImageUrls));
            row.put("submitTime", AdminHostingConvertHelper.formatDateTime(
                    item.getSubmitTime() != null ? item.getSubmitTime() : item.getCreateTime()));
            row.put("reviewComment", StringUtils.defaultString(item.getReviewComment()));
            row.put("reviewTime", AdminHostingConvertHelper.formatDateTime(item.getReviewTime()));
            return row;
        }).collect(Collectors.toList());
        return buildPageVo(rows, page.getTotal());
    }

    private String resolveCorrectStatusText(Integer status) {
        if (status == null) {
            return "待订正";
        }
        switch (status) {
            case 2:
                return "已提交";
            case 3:
                return "已通过";
            case 4:
                return "再订正";
            default:
                return "待订正";
        }
    }

    private String firstUrl(String urls) {
        if (StringUtils.isBlank(urls)) {
            return "";
        }
        String[] parts = urls.split(",");
        for (String part : parts) {
            if (StringUtils.isNotBlank(part)) {
                return part.trim();
            }
        }
        return "";
    }

    /**
     * 群成员分页
     */
private AdminPageVo pageGroupMembers(AdminEduPageBo bo) {
        LambdaQueryWrapper<HostingGroupMember> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StringUtils.isNotBlank(bo.getGroupNo()), HostingGroupMember::getGroupNo, bo.getGroupNo());
        wrapper.like(StringUtils.isNotBlank(bo.getKeyword()), HostingGroupMember::getUserNickname, bo.getKeyword());
        wrapper.orderByDesc(HostingGroupMember::getId);
        return toPageVo(hostingGroupMemberService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper), this::toGroupMemberRow);
    }

        /**
     * 群消息分页
     */
private AdminPageVo pageGroupMessages(AdminEduPageBo bo) {
        LambdaQueryWrapper<HostingGroupMessage> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StringUtils.isNotBlank(bo.getGroupNo()), HostingGroupMessage::getGroupNo, bo.getGroupNo());
        wrapper.like(StringUtils.isNotBlank(bo.getKeyword()), HostingGroupMessage::getContent, bo.getKeyword());
        wrapper.orderByDesc(HostingGroupMessage::getId);
        return toPageVo(hostingGroupMessageService.page(PageUtil.initPage(bo.getPage(), bo.getLimit()), wrapper), this::toGroupMessageRow);
    }

        /**
     * 学校实体转列表行
     */
private Map<String, Object> toSchoolRow(OrgInstitution entity) {
        if (entity == null) {
            return Collections.emptyMap();
        }
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("schoolName", entity.getName());
        row.put("schoolImage", entity.getLogo());
        row.put("address", entity.getAddress());
        row.put("contactPhone", entity.getContactPhone());
        row.put("longitude", entity.getLongitude());
        row.put("latitude", entity.getLatitude());
        row.put("status", AdminHostingConvertHelper.adminStatus(entity.getStatus()));
        row.put("createdAt", AdminHostingConvertHelper.formatDateTime(entity.getCreateTime()));
        return row;
    }

        /**
     * 教师实体转列表行
     */
private Map<String, Object> toTeacherRow(TeacherProfile entity) {
        if (entity == null) {
            return Collections.emptyMap();
        }
        UserEntity user = userService.getById(entity.getUserId());
        HostingUserRole role = hostingUserRoleService.getOne(new LambdaQueryWrapper<HostingUserRole>()
                .eq(HostingUserRole::getUserId, entity.getUserId())
                .eq(HostingUserRole::getRoleType, HostingConstant.ROLE_TEACHER)
                .last("limit 1"));
        List<Long> classIds = classIdsByTeacherUserId(entity.getUserId());
        List<OrgClass> boundClasses = classIds.isEmpty()
                ? new ArrayList<>()
                : orgClassService.listByIds(classIds);
        Long primaryClassId = classIds.isEmpty() ? null : classIds.get(0);
        OrgClass primaryClass = primaryClassId == null ? null : orgClassService.getById(primaryClassId);
        List<Long> gradeIds = boundClasses.stream()
                .map(OrgClass::getGradeId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        List<String> gradeNames = boundClasses.stream()
                .map(c -> {
                    if (c.getGradeId() == null) {
                        return c.getGrade();
                    }
                    OrgGrade grade = orgGradeService.getById(c.getGradeId());
                    return grade == null ? c.getGrade() : grade.getName();
                })
                .filter(StringUtils::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("userId", entity.getUserId());
        row.put("schoolId", entity.getInstitutionId());
        row.put("schoolName", StringUtils.defaultIfBlank(institutionName(entity.getInstitutionId()), "未关联机构"));
        row.put("classIds", classIds);
        row.put("classNames", boundClasses.stream().map(OrgClass::getName).collect(Collectors.joining("、")));
        row.put("gradeIds", gradeIds);
        row.put("gradeNames", String.join("、", gradeNames));
        row.put("gradeName", String.join("、", gradeNames));
        row.put("classId", primaryClassId);
        row.put("className", boundClasses.stream().map(OrgClass::getName).collect(Collectors.joining("、")));
        if (primaryClass != null && primaryClass.getGradeId() != null) {
            OrgGrade grade = orgGradeService.getById(primaryClass.getGradeId());
            row.put("gradeId", primaryClass.getGradeId());
            row.put("gradeName", grade == null ? primaryClass.getGrade() : grade.getName());
        }
        row.put("userNickname", user == null ? "" : user.getUserName());
        row.put("teacherName", entity.getName());
        row.put("avatar", StringUtils.defaultIfBlank(entity.getAvatar(), user == null ? "" : user.getAvatar()));
        row.put("gender", user != null && Objects.equals(user.getSex(), 2) ? "女" : "男");
        row.put("birthMonth", "");
        row.put("teacherType", StringUtils.defaultIfBlank(entity.getTitle(), "全职"));
        row.put("jobNo", entity.getJobNo());
        row.put("phone", entity.getPhone());
        row.put("status", role == null ? 1 : AdminHostingConvertHelper.adminStatus(role.getStatus()));
        row.put("createdAt", AdminHostingConvertHelper.formatDateTime(entity.getCreateTime()));
        return row;
    }

        /**
     * 班级实体转列表行
     */
private Map<String, Object> toClassRow(OrgClass entity) {
        if (entity == null) {
            return Collections.emptyMap();
        }
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("schoolId", entity.getInstitutionId());
        row.put("schoolName", institutionName(entity.getInstitutionId()));
        row.put("gradeId", entity.getGradeId());
        if (entity.getGradeId() != null) {
            OrgGrade grade = orgGradeService.getById(entity.getGradeId());
            row.put("gradeName", grade == null ? entity.getGrade() : grade.getName());
        } else {
            row.put("gradeName", entity.getGrade());
        }
        List<ClassTeacherBriefVo> teachers = hostingOrgBindService.listTeachersByClassId(entity.getId());
        row.put("teachers", teachers);
        row.put("teacherName", teachers.stream()
                .map(ClassTeacherBriefVo::getTeacherName)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining("、")));
        row.put("className", entity.getName());
        row.put("studentCount", entity.getStudentCount());
        row.put("status", ClassStatus.DISABLED.getCode().equals(entity.getStatus()) ? 0 : 1);
        List<ClassScheduleVo> schedules = hostingClassScheduleService.listByClassId(entity.getId());
        row.put("schedules", schedules);
        if (!schedules.isEmpty()) {
            ClassScheduleVo first = schedules.get(0);
            row.put("classStartTime", first.getClassStartTime());
            row.put("classEndTime", first.getClassEndTime());
            row.put("pickupDeadlineTime", first.getPickupDeadlineTime());
            row.put("overtimeMinutes", first.getOvertimeMinutes());
        }
        row.put("createdAt", AdminHostingConvertHelper.formatDateTime(entity.getCreateTime()));
        return row;
    }

    private Map<String, Object> toGradeRow(OrgGrade entity) {
        if (entity == null) {
            return Collections.emptyMap();
        }
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("gradeId", entity.getId());
        row.put("gradeName", entity.getName());
        row.put("name", entity.getName());
        row.put("schoolId", entity.getInstitutionId());
        row.put("schoolName", institutionName(entity.getInstitutionId()));
        row.put("sortNo", entity.getSortNo());
        row.put("status", AdminHostingConvertHelper.adminStatus(entity.getStatus()));
        row.put("createdAt", AdminHostingConvertHelper.formatDateTime(entity.getCreateTime()));
        return row;
    }

    /**
     * 学员实体转列表行
     */
    private Map<String, Object> toStudentRow(StudentProfile entity) {
        if (entity == null) {
            return Collections.emptyMap();
        }
        ParentProfile parent = parentByStudentId(entity.getId());
        StudentGuardian guardian = primaryGuardianByStudentId(entity.getId());
        String parentName = parent == null ? "" : StringUtils.defaultString(parent.getName());
        String parentPhone = parent == null ? "" : StringUtils.defaultString(parent.getPhone());
        if (guardian != null) {
            if (StringUtils.isBlank(parentName)) {
                parentName = StringUtils.defaultString(guardian.getName());
            }
            if (StringUtils.isBlank(parentPhone)) {
                parentPhone = StringUtils.defaultString(guardian.getPhone());
            }
        }
        List<ClassTeacherBriefVo> teachers = entity.getClassId() == null
                ? new ArrayList<>()
                : hostingOrgBindService.listTeachersByClassId(entity.getClassId());
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("studentId", entity.getId());
        row.put("schoolId", entity.getInstitutionId());
        row.put("schoolName", institutionName(entity.getInstitutionId()));
        row.put("campusId", entity.getCampusId());
        row.put("campusName", campusName(entity.getCampusId()));
        row.put("gradeId", entity.getGradeId());
        row.put("gradeName", entity.getGrade());
        row.put("classId", entity.getClassId());
        row.put("parentId", parent == null ? null : parent.getId());
        row.put("parentName", parentName);
        row.put("parentPhone", parentPhone);
        row.put("studentName", entity.getName());
        row.put("avatar", entity.getAvatar());
        row.put("sex", entity.getSex());
        row.put("height", entity.getHeight() == null ? "" : entity.getHeight() + "cm");
        row.put("weight", entity.getWeight() == null ? "" : entity.getWeight() + "kg");
        row.put("teachers", teachers);
        row.put("teacherName", teachers.stream()
                .map(ClassTeacherBriefVo::getTeacherName)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining("、")));
        row.put("className", className(entity.getClassId()));
        row.put("custodyClass", entity.getGroupName());
        row.put("points", entity.getPoints());
        row.put("studentNo", entity.getStudentNo());
        row.put("teacherComment", entity.getComment());
        row.put("allergyHistory", StringUtils.defaultString(entity.getAllergyHistory()));
        row.put("healthNote", StringUtils.defaultString(entity.getHealthNote()));
        row.put("packageName", StringUtils.defaultString(entity.getPackageName()));
        row.put("contractExpire", entity.getContractExpire() == null ? "" : entity.getContractExpire().toString());
        row.put("status", AdminHostingConvertHelper.adminStatus(entity.getStatus()));
        row.put("createdAt", AdminHostingConvertHelper.formatDateTime(entity.getCreateTime()));
        return row;
    }

        /**
     * 家长实体转列表行
     */
private Map<String, Object> toParentRow(ParentProfile entity) {
        if (entity == null) {
            return Collections.emptyMap();
        }
        List<Map<String, Object>> children = childrenBriefByParent(entity);
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("parentId", entity.getId());
        row.put("userId", entity.getUserId());
        row.put("parentName", entity.getName());
        row.put("phone", entity.getPhone());
        row.put("avatar", entity.getAvatar());
        row.put("points", entity.getPoints() == null ? 0 : entity.getPoints());
        row.put("children", children);
        row.put("childrenCount", children.size());
        String childrenText = children.stream()
                .map(item -> String.valueOf(item.getOrDefault("studentName", "")))
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining("、"));
        row.put("childrenText", StringUtils.defaultIfBlank(childrenText, "暂无"));
        row.put("createdAt", AdminHostingConvertHelper.formatDateTime(entity.getCreateTime()));
        return row;
    }

        /**
     * 考勤实体转列表行
     */
private Map<String, Object> toAttendanceRow(AttendanceRecord entity) {
        StudentProfile student = studentProfileService.getById(entity.getStudentId());
        ParentProfile parent = student == null ? null : parentByStudentId(student.getId());
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("studentId", entity.getStudentId());
        row.put("parentId", parent == null ? null : parent.getId());
        row.put("schoolName", student == null ? "" : institutionName(student.getInstitutionId()));
        row.put("className", className(entity.getClassId()));
        row.put("studentName", student == null ? "" : student.getName());
        row.put("studentNo", student == null ? "" : student.getStudentNo());
        row.put("parentName", parent == null ? "" : parent.getName());
        row.put("parentPhone", parent == null ? "" : StringUtils.defaultString(parent.getPhone()));
        row.put("attendanceDate", entity.getAttendanceDate() == null ? "" : entity.getAttendanceDate().toString());
        row.put("signTime", AdminHostingConvertHelper.formatDateTime(entity.getCheckInTime()));
        row.put("status", attendanceStatusText(entity.getStatus()));
        row.put("statusCode", entity.getStatus());
        row.put("remark", entity.getRemark());
        row.put("createdAt", AdminHostingConvertHelper.formatDateTime(entity.getCreateTime()));
        row.put("operableToday", entity.getAttendanceDate() != null
                && entity.getAttendanceDate().isEqual(LocalDate.now()));
        return row;
    }

        /**
     * 接送实体转列表行
     */
private Map<String, Object> toTransferRow(PickupRequest entity) {
        StudentProfile student = studentProfileService.getById(entity.getStudentId());
        PickupVerifyRecord verify = pickupVerifyRecordService.getOne(new LambdaQueryWrapper<PickupVerifyRecord>()
                .eq(PickupVerifyRecord::getPickupRequestId, entity.getId())
                .orderByDesc(PickupVerifyRecord::getId).last("limit 1"));
        StudentGuardian guardian = entity.getGuardianId() == null ? null : studentGuardianService.getById(entity.getGuardianId());
        ParentProfile parent = student == null ? null : parentByStudentId(student.getId());
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("studentId", entity.getStudentId());
        row.put("parentId", parent == null ? null : parent.getId());
        row.put("schoolName", student == null ? "" : institutionName(student.getInstitutionId()));
        row.put("className", className(entity.getClassId()));
        row.put("studentName", student == null ? "" : student.getName());
        row.put("studentAvatar", student == null ? "" : student.getAvatar());
        row.put("studentCode", student == null ? "" : student.getStudentNo());
        row.put("parentName", parent == null ? "" : parent.getName());
        row.put("parentPhone", parent == null ? "" : StringUtils.defaultString(parent.getPhone()));
        row.put("authType", verifyMethodText(verify == null ? null : verify.getVerifyMethod()));
        List<String> transferImages = verify == null
                ? Collections.emptyList()
                : PickupPhotoHelper.parsePhotos(verify.getPhotoUrls(), verify.getPhotoUrl());
        row.put("transferImages", transferImages);
        row.put("transferImage", transferImages.isEmpty() ? "" : transferImages.get(0));
        row.put("pickupName", StringUtils.defaultIfBlank(entity.getGuardianName(), guardian == null ? "" : guardian.getName()));
        row.put("pickupAvatar", guardian == null ? "" : guardian.getAvatar());
        row.put("pickupPhone", guardian == null ? "" : guardian.getPhone());
        row.put("relation", guardian == null ? "" : guardian.getRelation());
        row.put("expectedTime", AdminHostingConvertHelper.formatDateTime(entity.getRequestTime()));
        row.put("actualTime", verify == null ? "" : AdminHostingConvertHelper.formatDateTime(verify.getVerifyTime()));
        int overtimeMinutes = resolvePickupOvertimeMinutes(entity);
        row.put("isOvertime", overtimeMinutes > 0 ? "是" : "否");
        row.put("overtimeMinutes", overtimeMinutes);
        row.put("remark", entity.getRemark());
        row.put("status", pickupStatusText(entity.getStatus()));
        row.put("transferTime", AdminHostingConvertHelper.formatDateTime(entity.getRequestTime()));
        return row;
    }

        /**
     * 请假实体转列表行
     */
private Map<String, Object> toLeaveRow(LeaveRequest entity) {
        if (entity == null) {
            return Collections.emptyMap();
        }
        StudentProfile student = studentProfileService.getById(entity.getStudentId());
        ParentProfile parent = parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                .eq(ParentProfile::getUserId, entity.getParentUserId()).last("limit 1"));
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("studentId", entity.getStudentId());
        row.put("parentId", parent == null ? null : parent.getId());
        row.put("schoolName", student == null ? "" : institutionName(student.getInstitutionId()));
        row.put("className", student == null ? "" : className(student.getClassId()));
        row.put("studentName", student == null ? "" : student.getName());
        row.put("studentNo", student == null ? "" : student.getStudentNo());
        row.put("parentName", parent == null ? "" : parent.getName());
        row.put("parentPhone", parent == null ? "" : parent.getPhone());
        row.put("leaveType", leaveTypeText(entity.getLeaveType()));
        row.put("startTime", AdminHostingConvertHelper.formatDateTime(entity.getStartTime()));
        row.put("endTime", AdminHostingConvertHelper.formatDateTime(entity.getEndTime()));
        row.put("reason", entity.getReason());
        row.put("status", leaveStatusText(entity.getStatus()));
        row.put("approveRemark", entity.getApproveRemark());
        row.put("approveTime", AdminHostingConvertHelper.formatDateTime(entity.getApproveTime()));
        row.put("createdAt", AdminHostingConvertHelper.formatDateTime(entity.getCreateTime()));
        return row;
    }

        /**
     * 作业实体转列表行
     */
private Map<String, Object> toHomeworkRow(HomeworkTask entity) {
        if (entity == null) {
            return Collections.emptyMap();
        }
        OrgClass clazz = orgClassService.getById(entity.getClassId());
        long submitted = homeworkSubmissionService.count(new LambdaQueryWrapper<HomeworkSubmission>().eq(HomeworkSubmission::getHomeworkId, entity.getId()));
        int studentCount = clazz == null || clazz.getStudentCount() == null ? 0 : clazz.getStudentCount();
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("schoolName", clazz == null ? "" : institutionName(clazz.getInstitutionId()));
        row.put("className", clazz == null ? "" : clazz.getName());
        row.put("subject", entity.getSubject());
        row.put("homeworkType", "课后巩固");
        row.put("title", entity.getTitle());
        row.put("description", entity.getDescription());
        row.put("publishTime", AdminHostingConvertHelper.formatDateTime(entity.getCreateTime()));
        row.put("deadline", AdminHostingConvertHelper.formatDateTime(entity.getDeadline()));
        row.put("content", StringUtils.defaultIfBlank(entity.getDescription(), entity.getTitle()));
        String attachmentUrls = StringUtils.defaultString(entity.getAttachmentUrls());
        List<String> attachmentImages = HomeworkAttachmentUtil.resolveImageUrls(attachmentUrls);
        row.put("attachmentUrls", attachmentUrls);
        row.put("attachmentImageUrls", String.join(",", attachmentImages));
        row.put("attachmentImageUrl", attachmentImages.isEmpty() ? "" : attachmentImages.get(0));
        row.put("sampleAudioUrl", HomeworkAttachmentUtil.resolveSampleAudioUrl(attachmentUrls));
        row.put("sampleVideoUrl", HomeworkAttachmentUtil.resolveSampleVideoUrl(attachmentUrls));
        row.put("durationMinutes", 30);
        row.put("submittedCount", submitted);
        row.put("pendingCount", Math.max(studentCount - submitted, 0));
        return row;
    }

        /**
     * 错题实体转列表行
     */
private Map<String, Object> toMistakeRow(WrongQuestion entity) {
        if (entity == null) {
            return Collections.emptyMap();
        }
        long errorCount = wrongQuestionStudentService.count(new LambdaQueryWrapper<WrongQuestionStudent>()
                .eq(WrongQuestionStudent::getWrongQuestionId, entity.getId()));
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("subjectName", entity.getSubject());
        row.put("grade", entity.getGrade());
        row.put("knowledgePoint", entity.getKnowledgePoint());
        row.put("questionType", entity.getQuestionType());
        row.put("questionTitle", entity.getTitle());
        String imageUrls = StringUtils.defaultString(entity.getImageUrls());
        row.put("imageUrls", imageUrls);
        row.put("imageUrl", firstUrl(imageUrls));
        row.put("correctAnswer", entity.getCorrectAnswer());
        row.put("analysis", entity.getAnalysis());
        row.put("errorCount", errorCount);
        long passedCount = wrongQuestionStudentService.count(new LambdaQueryWrapper<WrongQuestionStudent>()
                .eq(WrongQuestionStudent::getWrongQuestionId, entity.getId())
                .eq(WrongQuestionStudent::getCorrectStatus, 3));
        long submittedCount = wrongQuestionStudentService.count(new LambdaQueryWrapper<WrongQuestionStudent>()
                .eq(WrongQuestionStudent::getWrongQuestionId, entity.getId())
                .eq(WrongQuestionStudent::getCorrectStatus, 2));
        row.put("passedCount", passedCount);
        row.put("submittedCount", submittedCount);
        row.put("archiveStatus", Objects.equals(entity.getStatus(), 2) ? "已归档" : "正常");
        row.put("source", entity.getSource());
        row.put("createdAt", AdminHostingConvertHelper.formatDateTime(entity.getCreateTime()));
        return row;
    }

        /**
     * 托管群实体转列表行
     */
private Map<String, Object> toGroupRow(HostingGroup entity) {
        if (entity == null) {
            return Collections.emptyMap();
        }
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("ownerName", entity.getOwnerName());
        row.put("groupName", entity.getGroupName());
        row.put("groupNo", entity.getGroupNo());
        row.put("groupAvatar", entity.getGroupAvatar());
        row.put("memberCount", entity.getMemberCount());
        row.put("status", entity.getStatus());
        return row;
    }

        /**
     * 配置实体转列表行
     */
private Map<String, Object> toConfigRow(HostingConfig entity) {
        if (entity == null) {
            return Collections.emptyMap();
        }
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("configType", entity.getConfigType());
        row.put("configName", entity.getConfigName());
        row.put("sortNo", entity.getSortNo());
        row.put("remark", entity.getRemark());
        row.put("createdAt", AdminHostingConvertHelper.formatDateTime(entity.getCreateTime()));
        return row;
    }

        /**
     * 服务项目实体转列表行
     */
private Map<String, Object> toServiceRow(ServiceProject entity) {
        if (entity == null) {
            return Collections.emptyMap();
        }
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("schoolId", entity.getInstitutionId());
        row.put("schoolName", institutionName(entity.getInstitutionId()));
        row.put("projectName", entity.getProjectName());
        row.put("description", StringUtils.defaultString(entity.getDescription()));
        row.put("projectPrice", entity.getProjectPrice());
        row.put("durationDays", entity.getDurationDays());
        row.put("periodLabel", StringUtils.defaultIfBlank(entity.getPeriodLabel(), "月"));
        row.put("status", entity.getStatus());
        row.put("createdAt", AdminHostingConvertHelper.formatDateTime(entity.getCreateTime()));
        return row;
    }

        /**
     * 订单实体转列表行
     */
private Map<String, Object> toOrderRow(BillOrder entity) {
        if (entity == null) {
            return Collections.emptyMap();
        }
        ParentProfile parent = parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                .eq(ParentProfile::getUserId, entity.getParentUserId()).last("limit 1"));
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("parentId", parent == null ? null : parent.getId());
        row.put("schoolName", institutionName(entity.getInstitutionId()));
        row.put("parentName", parent == null ? "" : parent.getName());
        row.put("payUser", parent == null ? "" : parent.getName());
        row.put("phone", parent == null ? "" : parent.getPhone());
        row.put("projectName", entity.getTitle());
        row.put("orderNo", entity.getBillNo());
        row.put("projectAmount", entity.getAmount());
        row.put("discountAmount", entity.getDiscountAmount());
        row.put("payAmount", entity.getActualAmount());
        row.put("payType", entity.getFeeType());
        row.put("status", billStatusText(entity.getStatus()));
        row.put("payTime", AdminHostingConvertHelper.formatDateTime(entity.getPayTime()));
        row.put("createdAt", AdminHostingConvertHelper.formatDateTime(entity.getCreateTime()));
        return row;
    }

        /**
     * to Notice Row
     */
private Map<String, Object> toNoticeRow(NoticeAnnouncement entity, String schoolName) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("schoolName", schoolName);
        row.put("title", entity.getTitle());
        row.put("image", "");
        row.put("content", entity.getContent());
        row.put("createdAt", AdminHostingConvertHelper.formatDateTime(entity.getCreateTime()));
        return row;
    }

    /**
     * to Meal Row
     */
    private Map<String, Object> toMealRow(HostingMeal entity, String schoolName) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("schoolName", schoolName);
        row.put("mealDate", entity.getMealDate() == null ? "" : entity.getMealDate().toString());
        row.put("mealType", entity.getMealType());
        row.put("mealTypeText", mealTypeText(entity.getMealType()));
        row.put("title", entity.getTitle());
        row.put("content", entity.getContent());
        row.put("image", entity.getImage());
        row.put("createdAt", AdminHostingConvertHelper.formatDateTime(entity.getCreateTime()));
        return row;
    }

    private String mealTypeText(Integer mealType) {
        if (Objects.equals(mealType, 1)) {
            return "早餐";
        }
        if (Objects.equals(mealType, 2)) {
            return "午餐";
        }
        if (Objects.equals(mealType, 3)) {
            return "晚餐";
        }
        return "";
    }

        /**
     * to Homework Submitted Row
     */
private Map<String, Object> toHomeworkSubmittedRow(HomeworkSubmission entity) {
        StudentProfile student = studentProfileService.getById(entity.getStudentId());
        List<HomeworkSubmissionFile> files = homeworkSubmissionFileService.list(new LambdaQueryWrapper<HomeworkSubmissionFile>()
                .eq(HomeworkSubmissionFile::getSubmissionId, entity.getId()));
        // 业务约定：1图片 2视频 3音频 4文件
        String imageUrls = files.stream()
                .filter(f -> Objects.equals(f.getFileType(), 1))
                .map(HomeworkSubmissionFile::getFileUrl)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining(","));
        String videoUrl = files.stream()
                .filter(f -> Objects.equals(f.getFileType(), 2))
                .map(HomeworkSubmissionFile::getFileUrl)
                .filter(StringUtils::isNotBlank)
                .findFirst().orElse("");
        String audioUrl = files.stream()
                .filter(f -> Objects.equals(f.getFileType(), 3))
                .map(HomeworkSubmissionFile::getFileUrl)
                .filter(StringUtils::isNotBlank)
                .findFirst().orElse("");
        String imageUrl = firstUrl(imageUrls);
        List<String> typeParts = new ArrayList<>();
        if (StringUtils.isNotBlank(imageUrls)) {
            typeParts.add("图片");
        }
        if (StringUtils.isNotBlank(videoUrl)) {
            typeParts.add("视频");
        }
        if (StringUtils.isNotBlank(audioUrl)) {
            typeParts.add("音频");
        }
        String answerType = typeParts.isEmpty()
                ? (StringUtils.isNotBlank(entity.getContent()) ? "文本" : "未提交附件")
                : String.join("+", typeParts);
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("homeworkId", entity.getHomeworkId());
        row.put("studentId", entity.getStudentId());
        row.put("studentName", student == null ? "" : student.getName());
        row.put("answerType", answerType);
        row.put("content", StringUtils.defaultString(entity.getContent()));
        row.put("imageUrls", imageUrls);
        row.put("imageUrl", imageUrl);
        row.put("videoUrl", videoUrl);
        row.put("audioUrl", audioUrl);
        row.put("submitTime", AdminHostingConvertHelper.formatDateTime(entity.getSubmitTime()));
        return row;
    }

        /**
     * to Group Member Row
     */
private Map<String, Object> toGroupMemberRow(HostingGroupMember entity) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("groupNo", entity.getGroupNo());
        row.put("userNickname", entity.getUserNickname());
        row.put("groupNickname", entity.getGroupNickname());
        row.put("userAvatar", entity.getUserAvatar());
        row.put("joinedAt", AdminHostingConvertHelper.formatDateTime(entity.getJoinedAt()));
        return row;
    }

        /**
     * to Group Message Row
     */
private Map<String, Object> toGroupMessageRow(HostingGroupMessage entity) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", entity.getId());
        row.put("groupNo", entity.getGroupNo());
        row.put("userNickname", entity.getUserNickname());
        row.put("userAvatar", entity.getUserAvatar());
        row.put("contentType", entity.getContentType());
        row.put("content", entity.getContent());
        row.put("sendTime", AdminHostingConvertHelper.formatDateTime(entity.getSendTime()));
        return row;
    }

        /**
     * save School
     */
private void saveSchool(Map<String, Object> data) {
        OrgInstitution entity = new OrgInstitution();
        entity.setName(getString(data, "schoolName"));
        entity.setLogo(getString(data, "schoolImage"));
        entity.setAddress(getString(data, "address"));
        entity.setContactPhone(getString(data, "contactPhone"));
        entity.setLongitude(getBigDecimal(data, "longitude"));
        entity.setLatitude(getBigDecimal(data, "latitude"));
        entity.setStatus(AdminHostingConvertHelper.toAdminStatus(getInteger(data, "status")));
        orgInstitutionService.save(entity);
        adminHostingOrgService.resolveDefaultCampusId(entity.getId());
    }

        /**
     * update School
     */
private void updateSchool(Long id, Map<String, Object> data) {
        OrgInstitution entity = orgInstitutionService.getById(id);
        if (entity == null) {
            throw new BizException("学校不存在");
        }
        if (data.containsKey("schoolName")) {
            entity.setName(getString(data, "schoolName"));
        }
        if (data.containsKey("schoolImage")) {
            entity.setLogo(getString(data, "schoolImage"));
        }
        if (data.containsKey("address")) {
            entity.setAddress(getString(data, "address"));
        }
        if (data.containsKey("contactPhone")) {
            entity.setContactPhone(getString(data, "contactPhone"));
        }
        if (data.containsKey("longitude")) {
            entity.setLongitude(getBigDecimal(data, "longitude"));
        }
        if (data.containsKey("latitude")) {
            entity.setLatitude(getBigDecimal(data, "latitude"));
        }
        if (data.containsKey("status")) {
            entity.setStatus(AdminHostingConvertHelper.toAdminStatus(getInteger(data, "status")));
        }
        orgInstitutionService.updateById(entity);
    }

        /**
     * save Teacher
     */
private void saveTeacher(Map<String, Object> data) {
        String phone = getString(data, "phone");
        if (StringUtils.isBlank(phone)) {
            throw new BizException("教师手机号不能为空");
        }
        List<Long> classIds = resolveTeacherClassIds(data);
        OrgClass primaryClass = null;
        if (!classIds.isEmpty()) {
            primaryClass = hostingOrgBindService.requireClass(classIds.get(0));
        }
        Long institutionId = getLong(data, "schoolId");
        if (institutionId == null && primaryClass != null) {
            institutionId = primaryClass.getInstitutionId();
        }
        if (institutionId == null) {
            OrgInstitution school = resolveSchoolByName(getString(data, "schoolName"));
            institutionId = school == null ? getLong(data, "institutionId") : school.getId();
        }
        Long campusId = getLong(data, "campusId");
        if (campusId == null && primaryClass != null) {
            campusId = primaryClass.getCampusId();
        }
        if (campusId == null && StringUtils.isNotBlank(getString(data, "campusName"))) {
            OrgCampus campus = orgCampusService.getOne(new LambdaQueryWrapper<OrgCampus>()
                    .eq(OrgCampus::getName, getString(data, "campusName")).last("limit 1"));
            if (campus != null) {
                campusId = campus.getId();
            }
        }
        adminHostingPermissionHelper.validateCampusAccess(campusId);
        Integer status = AdminHostingConvertHelper.toAdminStatus(getInteger(data, "status"));
        if (status == null) {
            status = HostingConstant.STATUS_NORMAL;
        }
        TeacherProfile profile = hostingAccountService.createOrUpdateTeacher(
                phone,
                getString(data, "teacherName"),
                institutionId,
                campusId,
                null,
                getString(data, "jobNo"),
                getString(data, "avatar"),
                status
        );
        if (!classIds.isEmpty()) {
            hostingOrgBindService.bindTeacherClasses(profile.getUserId(), classIds);
        }
    }

        /**
     * update Teacher
     */
private void updateTeacher(Long id, Map<String, Object> data) {
        TeacherProfile entity = teacherProfileService.getById(id);
        if (entity == null) {
            throw new BizException("教师不存在");
        }
        adminHostingPermissionHelper.validateCampusAccess(entity.getCampusId());
        List<Long> classIds = resolveTeacherClassIds(data);
        OrgClass primaryClass = null;
        if (!classIds.isEmpty()) {
            primaryClass = hostingOrgBindService.requireClass(classIds.get(0));
        }
        String phone = StringUtils.defaultIfBlank(getString(data, "phone"), entity.getPhone());
        Long campusId = data.containsKey("campusId") ? getLong(data, "campusId") : entity.getCampusId();
        if (campusId == null && primaryClass != null) {
            campusId = primaryClass.getCampusId();
        }
        adminHostingPermissionHelper.validateCampusAccess(campusId);
        Long institutionId = entity.getInstitutionId();
        if (primaryClass != null) {
            institutionId = primaryClass.getInstitutionId();
        }
        Integer status = data.containsKey("status")
                ? AdminHostingConvertHelper.toAdminStatus(getInteger(data, "status")) : null;
        TeacherProfile profile = hostingAccountService.createOrUpdateTeacher(
                phone,
                data.containsKey("teacherName") ? getString(data, "teacherName") : entity.getName(),
                institutionId,
                campusId,
                null,
                data.containsKey("jobNo") ? getString(data, "jobNo") : entity.getJobNo(),
                data.containsKey("avatar") ? getString(data, "avatar") : entity.getAvatar(),
                status
        );
        if (!classIds.isEmpty()) {
            hostingOrgBindService.bindTeacherClasses(profile.getUserId(), classIds);
        }
    }

        /**
     * save Class
     */
private void saveClass(Map<String, Object> data) {
        Long schoolId = getLong(data, "schoolId");
        OrgInstitution school = schoolId != null ? orgInstitutionService.getById(schoolId) : resolveSchoolByName(getString(data, "schoolName"));
        Long gradeId = getLong(data, "gradeId");
        Long campusId = null;
        if (gradeId != null) {
            OrgGrade grade = hostingOrgBindService.requireGrade(gradeId);
            campusId = grade.getCampusId();
            if (school == null) {
                school = orgInstitutionService.getById(grade.getInstitutionId());
            }
        } else if (school != null) {
            campusId = adminHostingOrgService.resolveDefaultCampusId(school.getId());
        }
        adminHostingPermissionHelper.validateCampusAccess(campusId);
        if (campusId == null && school != null) {
            campusId = adminHostingOrgService.resolveDefaultCampusId(school.getId());
        }
        if (campusId == null) {
            throw new BizException("校区不能为空，请先为学校配置默认校区");
        }
        OrgClass entity = new OrgClass();
        entity.setInstitutionId(school == null ? getLong(data, "institutionId") : school.getId());
        entity.setCampusId(campusId);
        entity.setGradeId(gradeId);
        if (gradeId != null) {
            OrgGrade grade = orgGradeService.getById(gradeId);
            entity.setGrade(grade == null ? getString(data, "gradeName") : grade.getName());
        } else {
            entity.setGrade(getString(data, "gradeName"));
        }
        entity.setName(getString(data, "className"));
        entity.setStatus(convertClassStatus(getInteger(data, "status")));
        orgClassService.save(entity);
        saveClassScheduleFromData(entity.getId(), data);
        Long teacherProfileId = getLong(data, "teacherId");
        if (teacherProfileId == null && StringUtils.isNotBlank(getString(data, "teacherName"))) {
            TeacherProfile teacher = teacherProfileService.getOne(new LambdaQueryWrapper<TeacherProfile>()
                    .eq(TeacherProfile::getName, getString(data, "teacherName")).last("limit 1"));
            teacherProfileId = teacher == null ? null : teacher.getId();
        }
        if (teacherProfileId != null) {
            TeacherProfile teacher = teacherProfileService.getById(teacherProfileId);
            if (teacher != null) {
                bindTeacherClassMerged(teacher.getUserId(), entity.getId());
            }
        }
    }

        /**
     * update Class
     */
private void updateClass(Long id, Map<String, Object> data) {
        OrgClass entity = orgClassService.getById(id);
        if (entity == null) {
            throw new BizException("班级不存在");
        }
        adminHostingPermissionHelper.validateCampusAccess(entity.getCampusId());
        if (data.containsKey("schoolId") || data.containsKey("schoolName")) {
            Long schoolId = getLong(data, "schoolId");
            OrgInstitution school = schoolId != null ? orgInstitutionService.getById(schoolId) : resolveSchoolByName(getString(data, "schoolName"));
            if (school != null) {
                entity.setInstitutionId(school.getId());
                entity.setCampusId(adminHostingOrgService.resolveDefaultCampusId(school.getId()));
            }
        }
        if (data.containsKey("gradeId")) {
            Long gradeId = getLong(data, "gradeId");
            entity.setGradeId(gradeId);
            if (gradeId != null) {
                OrgGrade grade = orgGradeService.getById(gradeId);
                entity.setGrade(grade == null ? getString(data, "gradeName") : grade.getName());
                if (grade != null) {
                    entity.setCampusId(grade.getCampusId());
                    entity.setInstitutionId(grade.getInstitutionId());
                }
            }
        }
        if (data.containsKey("className")) {
            entity.setName(getString(data, "className"));
        }
        if (data.containsKey("status")) {
            entity.setStatus(convertClassStatus(getInteger(data, "status")));
        }
        orgClassService.updateById(entity);
        if (data.containsKey("classStartTime") || data.containsKey("schedules")) {
            saveClassScheduleFromData(entity.getId(), data);
        }
        List<Long> classIds = getClassIds(data);
        if (classIds.isEmpty() && getLong(data, "teacherId") != null) {
            TeacherProfile teacher = teacherProfileService.getById(getLong(data, "teacherId"));
            if (teacher != null) {
                bindTeacherClassMerged(teacher.getUserId(), entity.getId());
            }
        }
    }

        /**
     * save Student
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveStudent(Map<String, Object> data) {
        saveStudentAndReturn(data);
    }

    private StudentProfile saveStudentAndReturn(Map<String, Object> data) {
        OrgClass clazz = null;
        Long classId = getLong(data, "classId");
        if (classId != null) {
            clazz = hostingOrgBindService.requireClass(classId);
        }
        if (clazz == null) {
            clazz = resolveClassByName(getString(data, "className"));
        }
        if (clazz != null) {
            adminHostingPermissionHelper.validateCampusAccess(clazz.getCampusId());
        }
        StudentProfile entity = new StudentProfile();
        if (clazz != null) {
            hostingOrgBindService.syncStudentOrgFromClass(entity, clazz);
        } else {
            entity.setInstitutionId(getLong(data, "institutionId"));
            entity.setCampusId(getLong(data, "campusId"));
            entity.setClassId(getLong(data, "classId"));
            entity.setGradeId(getLong(data, "gradeId"));
            entity.setGrade(getString(data, "gradeName"));
        }
        if (entity.getInstitutionId() == null) {
            entity.setInstitutionId(getLong(data, "schoolId"));
        }
        entity.setName(getString(data, "studentName"));
        entity.setAvatar(getString(data, "avatar"));
        entity.setSex(getInteger(data, "sex"));
        entity.setHeight(getBigDecimal(data, "height"));
        entity.setWeight(getBigDecimal(data, "weight"));
        entity.setGroupName(getString(data, "custodyClass"));
        entity.setStudentNo(hostingStudentNoHelper.generateUniqueStudentNo());
        entity.setComment(getString(data, "teacherComment"));
        entity.setAllergyHistory(getString(data, "allergyHistory"));
        entity.setHealthNote(getString(data, "healthNote"));
        entity.setPoints(getInteger(data, "points"));
        entity.setStatus(AdminHostingConvertHelper.toAdminStatus(getInteger(data, "status")));
        studentProfileService.save(entity);
        if (clazz != null) {
            StudentClassRelation relation = new StudentClassRelation();
            relation.setStudentId(entity.getId());
            relation.setClassId(clazz.getId());
            relation.setStatus(HostingConstant.STATUS_NORMAL);
            studentClassRelationService.save(relation);
        }
        syncStudentGuardian(entity.getId(), data);
        // 家长已存在则立即关联；不存在则只记下监护人手机号，待「家长管理」新增同号家长时再回绑
        linkExistingParentByPhone(entity.getId(), data);
        return entity;
    }

    /**
     * 按手机号关联已有家长：有则绑定亲子关系并尝试挂待绑定套餐；无则静默跳过（手机号已写在监护人表）。
     */
    private void linkExistingParentByPhone(Long studentId, Map<String, Object> data) {
        String parentPhone = StringUtils.defaultIfBlank(getString(data, "parentPhone"), getString(data, "phone"));
        if (StringUtils.isBlank(parentPhone)) {
            return;
        }
        ParentProfile parent = parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                .eq(ParentProfile::getPhone, parentPhone.trim())
                .last("limit 1"));
        if (parent == null || parent.getUserId() == null) {
            return;
        }
        String relation = StringUtils.defaultIfBlank(getString(data, "parentRelation"), "监护人");
        hostingAccountService.bindStudentParent(studentId, parent.getUserId(), relation, true);
        hostingAccountService.syncStudentPrimaryParent(
                studentId,
                parent.getPhone(),
                StringUtils.defaultIfBlank(getString(data, "parentName"), parent.getName()),
                relation,
                StringUtils.defaultIfBlank(getString(data, "parentAvatar"), parent.getAvatar()));
        StudentProfile student = studentProfileService.getById(studentId);
        hostingContractService.bindPendingFirstPackageIfAny(parent, student);
    }

        /**
     * update Student
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateStudent(Long id, Map<String, Object> data) {
        StudentProfile entity = studentProfileService.getById(id);
        if (entity == null) {
            throw new BizException("学员不存在");
        }
        if (data.containsKey("studentName")) {
            entity.setName(getString(data, "studentName"));
        }
        if (data.containsKey("classId")) {
            Long classId = getLong(data, "classId");
            if (classId != null) {
                OrgClass clazz = hostingOrgBindService.requireClass(classId);
                adminHostingPermissionHelper.validateCampusAccess(clazz.getCampusId());
                hostingOrgBindService.rebindStudentClass(id, classId);
                entity = studentProfileService.getById(id);
            }
        } else if (data.containsKey("className")) {
            OrgClass clazz = resolveClassByName(getString(data, "className"));
            if (clazz != null) {
                hostingOrgBindService.rebindStudentClass(id, clazz.getId());
                entity = studentProfileService.getById(id);
            }
        }
        if (data.containsKey("avatar")) {
            entity.setAvatar(getString(data, "avatar"));
        }
        if (data.containsKey("sex")) {
            entity.setSex(getInteger(data, "sex"));
        }
        if (data.containsKey("height")) {
            entity.setHeight(getBigDecimal(data, "height"));
        }
        if (data.containsKey("weight")) {
            entity.setWeight(getBigDecimal(data, "weight"));
        }
        if (data.containsKey("custodyClass")) {
            entity.setGroupName(getString(data, "custodyClass"));
        }
        if (StringUtils.isBlank(entity.getStudentNo())) {
            entity.setStudentNo(hostingStudentNoHelper.generateUniqueStudentNo());
        }
        if (data.containsKey("teacherComment")) {
            entity.setComment(getString(data, "teacherComment"));
        }
        if (data.containsKey("allergyHistory")) {
            entity.setAllergyHistory(getString(data, "allergyHistory"));
        }
        if (data.containsKey("healthNote")) {
            entity.setHealthNote(getString(data, "healthNote"));
        }
        if (data.containsKey("points")) {
            entity.setPoints(getInteger(data, "points"));
        }
        if (data.containsKey("status")) {
            entity.setStatus(AdminHostingConvertHelper.toAdminStatus(getInteger(data, "status")));
        }
        studentProfileService.updateById(entity);
        syncStudentGuardian(id, data);
        // 编辑时若家长账号已建好，可按手机号补绑亲子关系与待绑定套餐
        linkExistingParentByPhone(id, data);
    }

    /**
     * 仅保存学员监护人信息（可先记下手机号）；不强制已有家长账号。
     * 家长账号在「家长管理」新增同号，或「首次缴费录入」时创建并回绑。
     */
    private void syncStudentGuardian(Long studentId, Map<String, Object> data) {
        String parentPhone = StringUtils.defaultIfBlank(getString(data, "parentPhone"), getString(data, "phone"));
        if (StringUtils.isBlank(parentPhone)) {
            Long parentId = getLong(data, "parentId");
            if (parentId != null) {
                ParentProfile parent = parentProfileService.getById(parentId);
                if (parent != null && StringUtils.isNotBlank(parent.getPhone())) {
                    parentPhone = parent.getPhone();
                }
            }
        }
        if (StringUtils.isBlank(parentPhone)) {
            return;
        }
        String parentName = HostingPhoneHelper.resolveNickname(getString(data, "parentName"), parentPhone);
        String relation = StringUtils.defaultIfBlank(getString(data, "parentRelation"), "监护人");
        String avatar = getString(data, "parentAvatar");

        LambdaQueryWrapper<StudentGuardian> gqw = new LambdaQueryWrapper<>();
        gqw.eq(StudentGuardian::getStudentId, studentId)
                .eq(StudentGuardian::getStatus, HostingConstant.STATUS_NORMAL)
                .orderByAsc(StudentGuardian::getId)
                .last("limit 1");
        StudentGuardian guardian = studentGuardianService.getOne(gqw, false);
        if (guardian == null) {
            guardian = new StudentGuardian();
            guardian.setStudentId(studentId);
            guardian.setStatus(HostingConstant.STATUS_NORMAL);
        }
        guardian.setName(parentName);
        guardian.setRelation(relation);
        guardian.setPhone(parentPhone.trim());
        if (avatar != null) {
            guardian.setAvatar(avatar);
        }
        if (guardian.getId() == null) {
            studentGuardianService.save(guardian);
        } else {
            studentGuardianService.updateById(guardian);
        }
    }

    private void saveParentChild(Map<String, Object> data) {
        ParentProfile parent = null;
        Long parentId = getLong(data, "parentId");
        if (parentId != null) {
            parent = parentProfileService.getById(parentId);
        }
        if (parent != null) {
            data.put("parentPhone", StringUtils.defaultIfBlank(getString(data, "parentPhone"), parent.getPhone()));
            data.put("parentName", StringUtils.defaultIfBlank(getString(data, "parentName"), parent.getName()));
            data.put("parentAvatar", StringUtils.defaultIfBlank(getString(data, "parentAvatar"), parent.getAvatar()));
        } else {
            data.put("parentPhone", StringUtils.defaultIfBlank(getString(data, "parentPhone"), getString(data, "phone")));
        }
        StudentProfile student = saveStudentAndReturn(data);
        if (parent != null) {
            String relation = StringUtils.defaultIfBlank(getString(data, "parentRelation"), "监护人");
            if (StringUtils.isNotBlank(parent.getPhone())) {
                hostingAccountService.syncStudentPrimaryParent(
                        student.getId(),
                        parent.getPhone(),
                        parent.getName(),
                        relation,
                        parent.getAvatar());
            } else if (parent.getUserId() != null) {
                // 无手机号时仍按档案 userId 写入亲子关系，避免孩子列表示有、列表汇总为空
                hostingAccountService.bindStudentParent(student.getId(), parent.getUserId(), relation, true);
            }
            hostingContractService.bindPendingFirstPackageIfAny(parent, student);
        }
    }

    private void createPendingFirstPackage(ParentProfile parent, Map<String, Object> data) {
        Long packageId = getLong(data, "packageId");
        if (parent == null || packageId == null) {
            return;
        }
        ServiceProject project = serviceProjectService.getById(packageId);
        if (project == null || !Objects.equals(project.getStatus(), 1)) {
            throw new BizException("套餐不存在或已停用");
        }
        String startText = getString(data, "serviceStartDate");
        String endText = getString(data, "serviceEndDate");
        if (StringUtils.isBlank(startText) || StringUtils.isBlank(endText)) {
            throw new BizException("选择套餐时请填写服务起止日期");
        }
        LocalDate startDate = parseToLocalDate(startText);
        LocalDate endDate = parseToLocalDate(endText);
        if (endDate.isBefore(startDate)) {
            throw new BizException("服务结束日期不能早于开始日期");
        }
        BigDecimal amount = defaultAmount(getBigDecimal(data, "amount"));
        BigDecimal discount = defaultAmount(getBigDecimal(data, "discountAmount"));
        BigDecimal actual = defaultAmount(getBigDecimal(data, "actualAmount"));
        if (discount.compareTo(amount) > 0) {
            throw new BizException("优惠金额不能大于应付金额");
        }
        BigDecimal expected = amount.subtract(discount);
        if (expected.compareTo(BigDecimal.ZERO) < 0) {
            expected = BigDecimal.ZERO;
        }
        if (actual.compareTo(expected) != 0) {
            actual = expected;
        }

        LocalDateTime payTime = LocalDateTime.now();
        String payTimeText = getString(data, "payTime");
        if (StringUtils.isNotBlank(payTimeText)) {
            try {
                payTime = LocalDateTime.parse(payTimeText, DATE_TIME);
            } catch (Exception ignored) {
                // keep now
            }
        }

        BillOrder bill = new BillOrder();
        bill.setBillNo("HB" + GenUtil.genOrderNo());
        bill.setStudentId(null);
        bill.setParentUserId(parent.getUserId());
        bill.setInstitutionId(project.getInstitutionId());
        // ServiceProject 无校区字段；待绑定阶段优先取入参，绑定孩子时再按学员补全
        bill.setCampusId(getLong(data, "campusId"));
        bill.setFeeType(FEE_TYPE_FIRST_PENDING);
        bill.setPackageId(project.getId());
        bill.setBillPeriod(startDate + "~" + endDate);
        bill.setTitle(StringUtils.defaultIfBlank(project.getProjectName(), "首次缴费套餐"));
        bill.setAmount(amount);
        bill.setDiscountAmount(discount);
        bill.setActualAmount(actual);
        bill.setStatus(BillStatus.PAID.getCode());
        bill.setPayTime(payTime);
        bill.setPayChannel(StringUtils.defaultIfBlank(getString(data, "payChannel"), "线下现金"));
        billOrderService.save(bill);

        BillItem item = new BillItem();
        item.setBillId(bill.getId());
        item.setItemName(project.getProjectName());
        item.setAmount(amount);
        item.setRemark(StringUtils.defaultIfBlank(project.getDescription(), "待绑定学员"));
        billItemService.save(item);
    }

    private BigDecimal defaultAmount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private void saveGrade(Map<String, Object> data) {
        com.sqx.app.hosting.admin.domain.bo.AdminGradeSaveBo bo = new com.sqx.app.hosting.admin.domain.bo.AdminGradeSaveBo();
        bo.setInstitutionId(getLong(data, "schoolId"));
        bo.setCampusId(getLong(data, "campusId"));
        bo.setName(StringUtils.defaultIfBlank(getString(data, "gradeName"), getString(data, "name")));
        bo.setSortNo(getInteger(data, "sortNo"));
        bo.setStatus(AdminHostingConvertHelper.toAdminStatus(getInteger(data, "status")));
        adminHostingOrgService.saveGrade(bo);
    }

    private void updateGrade(Long id, Map<String, Object> data) {
        com.sqx.app.hosting.admin.domain.bo.AdminGradeSaveBo bo = new com.sqx.app.hosting.admin.domain.bo.AdminGradeSaveBo();
        bo.setId(id);
        bo.setInstitutionId(getLong(data, "schoolId"));
        bo.setCampusId(getLong(data, "campusId"));
        if (data.containsKey("gradeName")) {
            bo.setName(getString(data, "gradeName"));
        } else if (data.containsKey("name")) {
            bo.setName(getString(data, "name"));
        }
        bo.setSortNo(getInteger(data, "sortNo"));
        if (data.containsKey("status")) {
            bo.setStatus(AdminHostingConvertHelper.toAdminStatus(getInteger(data, "status")));
        }
        adminHostingOrgService.updateGrade(bo);
    }

    private List<Long> getClassIds(Map<String, Object> data) {
        List<Long> classIds = new ArrayList<>();
        Long classId = getLong(data, "classId");
        if (classId != null) {
            classIds.add(classId);
        }
        Object raw = data.get("classIds");
        if (raw instanceof List) {
            for (Object item : (List<?>) raw) {
                if (item instanceof Number) {
                    classIds.add(((Number) item).longValue());
                } else if (item != null && StringUtils.isNotBlank(String.valueOf(item))) {
                    classIds.add(Long.parseLong(String.valueOf(item)));
                }
            }
        }
        return classIds.stream().distinct().collect(Collectors.toList());
    }

    private List<Long> getGradeIds(Map<String, Object> data) {
        List<Long> gradeIds = new ArrayList<>();
        Long gradeId = getLong(data, "gradeId");
        if (gradeId != null) {
            gradeIds.add(gradeId);
        }
        Object raw = data.get("gradeIds");
        if (raw instanceof List) {
            for (Object item : (List<?>) raw) {
                if (item instanceof Number) {
                    gradeIds.add(((Number) item).longValue());
                } else if (item != null && StringUtils.isNotBlank(String.valueOf(item))) {
                    gradeIds.add(Long.parseLong(String.valueOf(item)));
                }
            }
        }
        return gradeIds.stream().distinct().collect(Collectors.toList());
    }

    /**
     * 解析教师绑定班级：显式 classIds + 所选 gradeIds 下全部班级。
     */
    private List<Long> resolveTeacherClassIds(Map<String, Object> data) {
        List<Long> classIds = getClassIds(data);
        if (!classIds.isEmpty()) {
            return classIds;
        }
        List<Long> gradeIds = getGradeIds(data);
        if (gradeIds.isEmpty()) {
            return classIds;
        }
        Long schoolId = getLong(data, "schoolId");
        LambdaQueryWrapper<OrgClass> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(OrgClass::getGradeId, gradeIds);
        wrapper.eq(schoolId != null, OrgClass::getInstitutionId, schoolId);
        return orgClassService.list(wrapper).stream()
                .map(OrgClass::getId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * save Parent
     */
    private void saveParent(Map<String, Object> data) {
        String phone = getString(data, "phone");
        if (StringUtils.isBlank(phone)) {
            throw new BizException("家长手机号不能为空");
        }
        phone = phone.trim();
        ParentProfile parent = hostingAccountService.createParent(phone, getString(data, "parentName"));
        if (parent != null && data.containsKey("avatar") && StringUtils.isNotBlank(getString(data, "avatar"))) {
            parent.setAvatar(getString(data, "avatar"));
            parentProfileService.updateById(parent);
        }
        // 仅选套餐、未选学员：保存待绑定首次缴费（可按名额生成多份，一对一挂到多个孩子）；若手机号下已有学员则随后自动挂上
        if (parent != null && getLong(data, "packageId") != null && getLong(data, "studentId") == null) {
            Long schoolId = getLong(data, "schoolId");
            Long packageId = getLong(data, "packageId");
            ServiceProject project = serviceProjectService.getById(packageId);
            if (project == null || !Objects.equals(project.getStatus(), 1)) {
                throw new BizException("套餐不存在或已停用");
            }
            if (schoolId == null) {
                throw new BizException("选择套餐前请先选择学校");
            }
            if (project.getInstitutionId() != null && !Objects.equals(project.getInstitutionId(), schoolId)) {
                throw new BizException("所选套餐不属于该学校，请重新选择");
            }
            int quantity = resolvePendingPackageQuantity(data);
            for (int i = 0; i < quantity; i++) {
                createPendingFirstPackage(parent, data);
            }
        }
        bindExistingStudentsByParentPhone(parent, phone, data);
    }

    /**
     * 新建家长后：按监护人手机号回绑已有学员，并将待绑定首单按创建顺序一对一挂到各孩子。
     * 支持「先建孩子记下手机号 → 再建家长」完整闭环。
     */
    private void bindExistingStudentsByParentPhone(ParentProfile parent, String phone, Map<String, Object> data) {
        if (parent == null || parent.getUserId() == null || StringUtils.isBlank(phone)) {
            return;
        }
        List<StudentProfile> students = listStudentsByGuardianPhone(phone.trim());
        if (students.isEmpty()) {
            return;
        }
        String relation = StringUtils.defaultIfBlank(getString(data, "parentRelation"), "监护人");
        Long schoolId = getLong(data, "schoolId");
        List<StudentProfile> ordered = new ArrayList<>();
        for (StudentProfile student : students) {
            if (student == null || student.getId() == null) {
                continue;
            }
            hostingAccountService.bindStudentParent(student.getId(), parent.getUserId(), relation, true);
            if (StringUtils.isNotBlank(parent.getPhone())) {
                hostingAccountService.syncStudentPrimaryParent(
                        student.getId(),
                        parent.getPhone(),
                        StringUtils.defaultIfBlank(getString(data, "parentName"), parent.getName()),
                        relation,
                        StringUtils.defaultIfBlank(getString(data, "parentAvatar"), parent.getAvatar()));
            }
            if (schoolId == null || Objects.equals(student.getInstitutionId(), schoolId)) {
                ordered.add(student);
            }
        }
        if (ordered.isEmpty()) {
            ordered.addAll(students.stream().filter(Objects::nonNull).collect(Collectors.toList()));
        }
        for (StudentProfile student : ordered) {
            hostingContractService.bindPendingFirstPackageIfAny(parent, student);
        }
    }

    /** 管理端预选套餐名额：默认 1；可按孩子数配置多份待绑定账单 */
    private int resolvePendingPackageQuantity(Map<String, Object> data) {
        Integer quantity = getInteger(data, "packageQuantity");
        if (quantity == null) {
            quantity = getInteger(data, "packageBindCount");
        }
        if (quantity == null || quantity < 1) {
            return 1;
        }
        return Math.min(quantity, 20);
    }

    private List<StudentProfile> listStudentsByGuardianPhone(String phone) {
        if (StringUtils.isBlank(phone)) {
            return Collections.emptyList();
        }
        List<Long> studentIds = studentGuardianService.list(new LambdaQueryWrapper<StudentGuardian>()
                        .eq(StudentGuardian::getPhone, phone.trim())
                        .and(w -> w.eq(StudentGuardian::getStatus, HostingConstant.STATUS_NORMAL)
                                .or()
                                .isNull(StudentGuardian::getStatus)))
                .stream()
                .map(StudentGuardian::getStudentId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (studentIds.isEmpty()) {
            return Collections.emptyList();
        }
        return studentProfileService.listByIds(studentIds).stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(StudentProfile::getId))
                .collect(Collectors.toList());
    }

    /**
     * update Parent
     */
    private void updateParent(Long id, Map<String, Object> data) {
        ParentProfile entity = parentProfileService.getById(id);
        if (entity == null) {
            throw new BizException("家长不存在");
        }
        if (data.containsKey("parentName")) {
            entity.setName(HostingPhoneHelper.resolveNickname(getString(data, "parentName"),
                    StringUtils.defaultIfBlank(getString(data, "phone"), entity.getPhone())));
        }
        if (data.containsKey("phone")) {
            entity.setPhone(getString(data, "phone"));
        }
        if (data.containsKey("points")) {
            entity.setPoints(getInteger(data, "points"));
        }
        if (data.containsKey("avatar")){
            entity.setAvatar(getString(data,"avatar"));
        }
        parentProfileService.updateById(entity);
    }

        /**
     * save Homework
     */
private void saveHomework(Map<String, Object> data) {
        // 与学员保存一致：优先 classId，其次 className（管理端表单多为名称）
        OrgClass clazz = null;
        Long classId = getLong(data, "classId");
        if (classId != null) {
            clazz = hostingOrgBindService.requireClass(classId);
        }
        if (clazz == null) {
            clazz = resolveClassByName(getString(data, "className"));
        }
        Long teacherUserId = resolveTeacherUserIdForAdminWrite(data, clazz == null ? null : clazz.getId());
        HomeworkTask entity = new HomeworkTask();
        entity.setTeacherUserId(teacherUserId);
        entity.setClassId(clazz == null ? null : clazz.getId());
        entity.setSubject(getString(data, "subject"));
        String content = getString(data, "content");
        entity.setTitle(StringUtils.defaultIfBlank(getString(data, "title"),
                StringUtils.defaultIfBlank(content, "作业")));
        entity.setDescription(content);
        entity.setAttachmentUrls(normalizeMediaUrls(getString(data, "attachmentUrls")));
        LocalDateTime deadline = null;
        String deadlineText = getString(data, "deadline");
        if (StringUtils.isNotBlank(deadlineText)) {
            try {
                if (deadlineText.length() >= 19) {
                    deadline = LocalDateTime.parse(deadlineText.substring(0, 19), DATE_TIME);
                } else if (deadlineText.length() >= 10) {
                    deadline = LocalDate.parse(deadlineText.substring(0, 10)).atTime(23, 59, 0);
                }
            } catch (Exception ignored) {
                deadline = null;
            }
        }
        if (deadline == null) {
            deadline = LocalDateTime.now().plusDays(7).withHour(23).withMinute(59).withSecond(0).withNano(0);
        }
        entity.setDeadline(deadline);
        entity.setAllowLateSubmit(getInteger(data, "allowLateSubmit") == null ? 0 : getInteger(data, "allowLateSubmit"));
        entity.setStatus(2);
        homeworkTaskService.save(entity);
    }

        /**
     * update Homework
     */
private void updateHomework(Long id, Map<String, Object> data) {
        HomeworkTask entity = homeworkTaskService.getById(id);
        if (entity == null) {
            throw new BizException("作业不存在");
        }
        if (data.containsKey("subject")) {
            entity.setSubject(getString(data, "subject"));
        }
        if (data.containsKey("content")) {
            entity.setDescription(getString(data, "content"));
        }
        if (data.containsKey("title") && StringUtils.isNotBlank(getString(data, "title"))) {
            entity.setTitle(getString(data, "title"));
        }
        if (data.containsKey("attachmentUrls")) {
            entity.setAttachmentUrls(normalizeMediaUrls(getString(data, "attachmentUrls")));
        }
        homeworkTaskService.updateById(entity);
    }

        /**
     * save Mistake
     */
private void saveMistake(Map<String, Object> data) {
        WrongQuestion entity = new WrongQuestion();
        Long teacherUserId = resolveTeacherUserIdForAdminWrite(data, null);
        entity.setTeacherUserId(teacherUserId);
        entity.setSubject(StringUtils.defaultIfBlank(getString(data, "subjectName"), "未分类"));
        entity.setGrade(getString(data, "grade"));
        entity.setKnowledgePoint(getString(data, "knowledgePoint"));
        entity.setQuestionType(getString(data, "questionType"));
        entity.setTitle(StringUtils.defaultIfBlank(getString(data, "questionTitle"),
                StringUtils.defaultIfBlank(getString(data, "title"), "错题")));
        entity.setCorrectAnswer(getString(data, "correctAnswer"));
        entity.setAnalysis(getString(data, "analysis"));
        entity.setImageUrls(normalizeMediaUrls(getString(data, "imageUrls")));
        entity.setStatus(WrongQuestionStatus.NORMAL);
        entity.setOcrSource(StringUtils.defaultIfBlank(getString(data, "ocrSource"), "manual"));
        wrongQuestionService.save(entity);
    }

    /**
     * 管理端写作业/错题时补齐 teacher_user_id（表字段非空）。
     * 优先级：显式 teacherUserId/teacherId → 班级绑定教师 → 任意教师档案。
     */
    private Long resolveTeacherUserIdForAdminWrite(Map<String, Object> data, Long classId) {
        Long teacherUserId = getLong(data, "teacherUserId");
        if (teacherUserId == null) {
            teacherUserId = getLong(data, "teacherId");
        }
        if (teacherUserId == null && classId != null) {
            teacherUserId = hostingOrgBindService.listTeachersByClassId(classId).stream()
                    .map(ClassTeacherBriefVo::getTeacherUserId)
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse(null);
        }
        if (teacherUserId == null) {
            TeacherProfile teacher = teacherProfileService.getOne(new LambdaQueryWrapper<TeacherProfile>()
                    .isNotNull(TeacherProfile::getUserId)
                    .orderByAsc(TeacherProfile::getId)
                    .last("limit 1"));
            teacherUserId = teacher == null ? null : teacher.getUserId();
        }
        if (teacherUserId == null) {
            throw new BizException("请指定教师，或先维护教师档案");
        }
        return teacherUserId;
    }

        /**
     * update Mistake
     */
private void updateMistake(Long id, Map<String, Object> data) {
        WrongQuestion entity = wrongQuestionService.getById(id);
        if (entity == null) {
            throw new BizException("错题不存在");
        }
        if (data.containsKey("subjectName")) {
            entity.setSubject(getString(data, "subjectName"));
        }
        if (data.containsKey("grade")) {
            entity.setGrade(getString(data, "grade"));
        }
        if (data.containsKey("knowledgePoint")) {
            entity.setKnowledgePoint(getString(data, "knowledgePoint"));
        }
        if (data.containsKey("questionType")) {
            entity.setQuestionType(getString(data, "questionType"));
        }
        if (data.containsKey("questionTitle")) {
            entity.setTitle(getString(data, "questionTitle"));
        }
        if (data.containsKey("correctAnswer")) {
            entity.setCorrectAnswer(getString(data, "correctAnswer"));
        }
        if (data.containsKey("analysis")) {
            entity.setAnalysis(getString(data, "analysis"));
        }
        if (data.containsKey("imageUrls")) {
            entity.setImageUrls(normalizeMediaUrls(getString(data, "imageUrls")));
        }
        wrongQuestionService.updateById(entity);
    }

    /** 逗号分隔媒体 URL 规范化 */
    private String normalizeMediaUrls(String raw) {
        if (StringUtils.isBlank(raw)) {
            return null;
        }
        return Arrays.stream(raw.split("[,，;\\n|]+"))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .collect(Collectors.joining(","));
    }

        /**
     * save Group
     */
private void saveGroup(Map<String, Object> data) {
        HostingGroup entity = new HostingGroup();
        entity.setOwnerName(getString(data, "ownerName"));
        String groupName = StringUtils.defaultIfBlank(getString(data, "groupName"), getString(data, "name"));
        if (StringUtils.isBlank(groupName)) {
            throw new BizException("群名称不能为空");
        }
        entity.setGroupName(groupName.trim());
        String groupNo = StringUtils.defaultIfBlank(getString(data, "groupNo"), getString(data, "groupNumber"));
        if (StringUtils.isBlank(groupNo)) {
            groupNo = "G" + GenUtil.genOrderNo();
        }
        entity.setGroupNo(groupNo.trim());
        entity.setGroupAvatar(getString(data, "groupAvatar"));
        Integer memberCount = getInteger(data, "memberCount");
        entity.setMemberCount(memberCount == null ? 0 : memberCount);
        Integer status = getInteger(data, "status");
        entity.setStatus(status == null ? HostingConstant.STATUS_NORMAL : status);
        hostingGroupService.save(entity);
    }

        /**
     * update Group
     */
private void updateGroup(Long id, Map<String, Object> data) {
        HostingGroup entity = hostingGroupService.getById(id);
        if (entity == null) {
            throw new BizException("群组不存在");
        }
        if (data.containsKey("ownerName")) {
            entity.setOwnerName(getString(data, "ownerName"));
        }
        if (data.containsKey("groupName")) {
            entity.setGroupName(getString(data, "groupName"));
        }
        if (data.containsKey("groupNo")) {
            entity.setGroupNo(getString(data, "groupNo"));
        }
        if (data.containsKey("memberCount")) {
            entity.setMemberCount(getInteger(data, "memberCount"));
        }
        if (data.containsKey("status")) {
            entity.setStatus(getInteger(data, "status"));
        }
        hostingGroupService.updateById(entity);
    }

        /**
     * save Config
     */
private void saveConfig(Map<String, Object> data) {
        HostingConfig entity = new HostingConfig();
        String configType = StringUtils.defaultIfBlank(getString(data, "configType"), getString(data, "configKey"));
        String configName = StringUtils.defaultIfBlank(getString(data, "configName"), getString(data, "configValue"));
        if (StringUtils.isBlank(configType)) {
            throw new BizException("配置类型不能为空");
        }
        if (StringUtils.isBlank(configName)) {
            throw new BizException("配置名称不能为空");
        }
        entity.setConfigType(configType.trim());
        entity.setConfigName(configName.trim());
        Integer sortNo = getInteger(data, "sortNo");
        entity.setSortNo(sortNo == null ? 0 : sortNo);
        entity.setRemark(getString(data, "remark"));
        hostingConfigService.save(entity);
    }

        /**
     * update Config
     */
private void updateConfig(Long id, Map<String, Object> data) {
        HostingConfig entity = hostingConfigService.getById(id);
        if (entity == null) {
            throw new BizException("配置不存在");
        }
        if (data.containsKey("configName")) {
            entity.setConfigName(getString(data, "configName"));
        }
        if (data.containsKey("sortNo")) {
            entity.setSortNo(getInteger(data, "sortNo"));
        }
        if (data.containsKey("remark")) {
            entity.setRemark(getString(data, "remark"));
        }
        hostingConfigService.updateById(entity);
    }

        /**
     * save Service
     */
private void saveService(Map<String, Object> data) {
        Long schoolId = getLong(data, "schoolId");
        OrgInstitution school = schoolId != null
                ? orgInstitutionService.getById(schoolId)
                : resolveSchoolByName(getString(data, "schoolName"));
        if (school == null) {
            throw new BizException("请选择学校");
        }
        Integer durationDays = getInteger(data, "durationDays");
        if (durationDays == null || durationDays <= 0) {
            throw new BizException("请填写有效天数（正整数）");
        }
        String periodLabel = StringUtils.trimToEmpty(getString(data, "periodLabel"));
        if (StringUtils.isBlank(periodLabel)) {
            throw new BizException("请选择计费周期");
        }
        ServiceProject entity = new ServiceProject();
        entity.setInstitutionId(school.getId());
        entity.setProjectName(getString(data, "projectName"));
        entity.setDescription(getString(data, "description"));
        entity.setProjectPrice(getBigDecimal(data, "projectPrice"));
        entity.setDurationDays(durationDays);
        entity.setPeriodLabel(periodLabel);
        entity.setStatus(getInteger(data, "status") == null ? 1 : getInteger(data, "status"));
        serviceProjectService.save(entity);
    }

        /**
     * update Service
     */
private void updateService(Long id, Map<String, Object> data) {
        ServiceProject entity = serviceProjectService.getById(id);
        if (entity == null) {
            throw new BizException("服务不存在");
        }
        if (data.containsKey("schoolId") || data.containsKey("schoolName")) {
            Long schoolId = getLong(data, "schoolId");
            OrgInstitution school = schoolId != null
                    ? orgInstitutionService.getById(schoolId)
                    : resolveSchoolByName(getString(data, "schoolName"));
            if (school == null) {
                throw new BizException("请选择学校");
            }
            entity.setInstitutionId(school.getId());
        }
        if (data.containsKey("projectName")) {
            entity.setProjectName(getString(data, "projectName"));
        }
        if (data.containsKey("description")) {
            entity.setDescription(getString(data, "description"));
        }
        if (data.containsKey("projectPrice")) {
            entity.setProjectPrice(getBigDecimal(data, "projectPrice"));
        }
        if (data.containsKey("durationDays")) {
            Integer durationDays = getInteger(data, "durationDays");
            if (durationDays == null || durationDays <= 0) {
                throw new BizException("请填写有效天数（正整数）");
            }
            entity.setDurationDays(durationDays);
        }
        if (data.containsKey("periodLabel")) {
            String periodLabel = StringUtils.trimToEmpty(getString(data, "periodLabel"));
            if (StringUtils.isBlank(periodLabel)) {
                throw new BizException("请选择计费周期");
            }
            entity.setPeriodLabel(periodLabel);
        }
        if (data.containsKey("status")) {
            entity.setStatus(getInteger(data, "status"));
        }
        serviceProjectService.updateById(entity);
    }

        /**
     * save Notice
     */
private void saveNotice(Map<String, Object> data) {
        Long institutionId = resolveInstitutionIdFromData(data);
        if (institutionId == null) {
            throw new BizException("学校不能为空");
        }
        NoticeAnnouncement entity = new NoticeAnnouncement();
        entity.setInstitutionId(institutionId);
        entity.setTitle(getString(data, "title"));
        entity.setContent(getString(data, "content"));
        entity.setStatus(1);
        entity.setScopeType(1);
        entity.setNoticeType(resolveNoticeType(data));
        entity.setPublishTime(LocalDateTime.now());
        noticeAnnouncementService.save(entity);
        broadcastNoticeToInbox(entity);
    }

    /**
     * 公告发布后同步写入家长/教师站内信。
     */
    private void broadcastNoticeToInbox(NoticeAnnouncement notice) {
        if (notice == null || notice.getId() == null || notice.getInstitutionId() == null) {
            return;
        }
        String title = StringUtils.defaultIfBlank(notice.getTitle(), "通知公告");
        String content = StringUtils.defaultIfBlank(notice.getContent(), title);
        String msgType = MessageType.NOTICE.getCode();

        LambdaQueryWrapper<StudentProfile> studentQw = new LambdaQueryWrapper<>();
        studentQw.eq(StudentProfile::getInstitutionId, notice.getInstitutionId())
                .eq(StudentProfile::getStatus, HostingConstant.STATUS_NORMAL);
        List<StudentProfile> students = studentProfileService.list(studentQw);
        if (!students.isEmpty()) {
            Set<Long> studentIds = students.stream().map(StudentProfile::getId).collect(Collectors.toSet());
            LambdaQueryWrapper<StudentParentRelation> parentQw = new LambdaQueryWrapper<>();
            parentQw.in(StudentParentRelation::getStudentId, studentIds);
            Set<Long> parentUserIds = new HashSet<>();
            for (StudentParentRelation relation : studentParentRelationService.list(parentQw)) {
                if (relation.getParentUserId() == null || !parentUserIds.add(relation.getParentUserId())) {
                    continue;
                }
                hostingNotificationService.send(
                        relation.getParentUserId(),
                        HostingRoleType.PARENT.getCode(),
                        msgType,
                        title,
                        content,
                        MessageType.NOTICE.getCode(),
                        notice.getId(),
                        "/packageCenter/pages/notice/detail?id=" + notice.getId());
            }
        }

        LambdaQueryWrapper<TeacherProfile> teacherQw = new LambdaQueryWrapper<>();
        teacherQw.eq(TeacherProfile::getInstitutionId, notice.getInstitutionId());
        Set<Long> teacherUserIds = new HashSet<>();
        for (TeacherProfile teacher : teacherProfileService.list(teacherQw)) {
            if (teacher.getUserId() == null || !teacherUserIds.add(teacher.getUserId())) {
                continue;
            }
            hostingNotificationService.send(
                    teacher.getUserId(),
                    HostingRoleType.TEACHER.getCode(),
                    msgType,
                    title,
                    content,
                    MessageType.NOTICE.getCode(),
                    notice.getId(),
                    "/packageMessage/pages/notice/detail?id=" + notice.getId());
        }
    }

        /**
     * update Notice
     */
private void updateNotice(Long id, Map<String, Object> data) {
        NoticeAnnouncement entity = noticeAnnouncementService.getById(id);
        if (entity == null) {
            throw new BizException("通知不存在");
        }
        if (data.containsKey("title")) {
            entity.setTitle(getString(data, "title"));
        }
        if (data.containsKey("content")) {
            entity.setContent(getString(data, "content"));
        }
        if (data.containsKey("noticeType")) {
            entity.setNoticeType(resolveNoticeType(data));
        }
        noticeAnnouncementService.updateById(entity);
    }

    /**
     * save Meal
     */
    private void saveMeal(Map<String, Object> data) {
        Long institutionId = resolveInstitutionIdFromData(data);
        if (institutionId == null) {
            throw new BizException("学校不能为空");
        }
        String mealDateText = getString(data, "mealDate");
        if (StringUtils.isBlank(mealDateText)) {
            throw new BizException("供餐日期不能为空");
        }
        LocalDate mealDate = parseToLocalDate(mealDateText);
        Integer mealType = resolveMealType(data);
        HostingMeal duplicated = hostingMealService.getOne(new LambdaQueryWrapper<HostingMeal>()
                .eq(HostingMeal::getInstitutionId, institutionId)
                .eq(HostingMeal::getMealDate, mealDate)
                .eq(HostingMeal::getMealType, mealType)
                .last("limit 1"));
        if (duplicated != null) {
            throw new BizException("该日期已存在" + mealTypeText(mealType) + "，请直接编辑或选择其他餐次");
        }
        HostingMeal entity = new HostingMeal();
        entity.setInstitutionId(institutionId);
        entity.setMealType(mealType);
        entity.setTitle(StringUtils.defaultIfBlank(getString(data, "title"), mealTypeText(mealType)));
        entity.setContent(getString(data, "content"));
        entity.setImage(getString(data, "image"));
        entity.setMealDate(mealDate);
        hostingMealService.save(entity);
    }

    /**
     * update Meal
     */
    private void updateMeal(Long id, Map<String, Object> data) {
        HostingMeal entity = hostingMealService.getById(id);
        if (entity == null) {
            throw new BizException("餐品不存在");
        }
        LocalDate mealDate = entity.getMealDate();
        if (data.containsKey("mealDate")) {
            String mealDateText = getString(data, "mealDate");
            if (StringUtils.isBlank(mealDateText)) {
                throw new BizException("供餐日期不能为空");
            }
            mealDate = parseToLocalDate(mealDateText);
            entity.setMealDate(mealDate);
        }
        Integer mealType = entity.getMealType();
        if (data.containsKey("mealType")) {
            mealType = resolveMealType(data);
            entity.setMealType(mealType);
        }
        if (mealDate != null && mealType != null) {
            HostingMeal duplicated = hostingMealService.getOne(new LambdaQueryWrapper<HostingMeal>()
                    .eq(HostingMeal::getInstitutionId, entity.getInstitutionId())
                    .eq(HostingMeal::getMealDate, mealDate)
                    .eq(HostingMeal::getMealType, mealType)
                    .ne(HostingMeal::getId, id)
                    .last("limit 1"));
            if (duplicated != null) {
                throw new BizException("该日期已存在" + mealTypeText(mealType) + "，请更换餐次");
            }
        }
        if (data.containsKey("title")) {
            entity.setTitle(StringUtils.defaultIfBlank(getString(data, "title"), mealTypeText(entity.getMealType())));
        }
        if (data.containsKey("content")) {
            entity.setContent(getString(data, "content"));
        }
        if (data.containsKey("image")) {
            entity.setImage(getString(data, "image"));
        }
        hostingMealService.updateById(entity);
    }

    private Integer resolveMealType(Map<String, Object> data) {
        Integer mealType = getInteger(data, "mealType");
        if (mealType == null) {
            throw new BizException("请选择餐次（早餐/午餐/晚餐）");
        }
        if (!Objects.equals(mealType, 1) && !Objects.equals(mealType, 2) && !Objects.equals(mealType, 3)) {
            throw new BizException("餐次仅支持早餐、午餐、晚餐");
        }
        return mealType;
    }

    private void updateOrder(Long id, Map<String, Object> data) {
        BillOrder entity = billOrderService.getById(id);
        if (entity == null) {
            throw new BizException("订单不存在");
        }
        if (isRefundRequest(data)) {
            refundOrder(entity);
            return;
        }
        if (BillStatus.PAID.getCode().equals(entity.getStatus())
                || BillStatus.REFUNDED.getCode().equals(entity.getStatus())) {
            throw new BizException("已支付/已退款订单不可修改优惠金额");
        }
        BigDecimal amount = data.containsKey("projectAmount")
                ? getBigDecimal(data, "projectAmount") : entity.getAmount();
        if (amount == null) {
            amount = entity.getAmount();
        }
        BigDecimal discount = data.containsKey("discountAmount")
                ? getBigDecimal(data, "discountAmount") : entity.getDiscountAmount();
        if (discount == null) {
            discount = BigDecimal.ZERO;
        }
        if (discount.compareTo(amount) > 0) {
            throw new BizException("优惠金额不能大于项目金额");
        }
        entity.setAmount(amount);
        entity.setDiscountAmount(discount);
        entity.setActualAmount(amount.subtract(discount));
        billOrderService.updateById(entity);

        StudentContract contract = studentContractService.getOne(new LambdaQueryWrapper<StudentContract>()
                .eq(StudentContract::getBillId, entity.getId()).last("limit 1"));
        if (contract == null && entity.getStudentId() != null) {
            contract = studentContractService.getOne(new LambdaQueryWrapper<StudentContract>()
                    .eq(StudentContract::getStudentId, entity.getStudentId()).last("limit 1"));
        }
        if (contract != null) {
            contract.setDiscountAmount(discount);
            if (contract.getBillId() == null) {
                contract.setBillId(entity.getId());
            }
            studentContractService.updateById(contract);
        }
    }

    private boolean isRefundRequest(Map<String, Object> data) {
        if (!data.containsKey("status")) {
            return false;
        }
        Object status = data.get("status");
        if (status instanceof Number) {
            return Objects.equals(((Number) status).intValue(), BillStatus.REFUNDED.getCode());
        }
        String text = String.valueOf(status).trim();
        return "已退款".equals(text) || "refund".equalsIgnoreCase(text) || "5".equals(text);
    }

    private void refundOrder(BillOrder entity) {
        if (BillStatus.REFUNDED.getCode().equals(entity.getStatus())) {
            throw new BizException("订单已退款");
        }
        if (!BillStatus.PAID.getCode().equals(entity.getStatus())) {
            throw new BizException("仅已支付订单可退款");
        }
        entity.setStatus(BillStatus.REFUNDED.getCode());
        billOrderService.updateById(entity);
        List<PaymentOrder> payments = paymentOrderService.list(new LambdaQueryWrapper<PaymentOrder>()
                .eq(PaymentOrder::getBillId, entity.getId())
                .orderByDesc(PaymentOrder::getId));
        for (PaymentOrder payment : payments) {
            if (!Objects.equals(payment.getStatus(), 5)) {
                payment.setStatus(5);
                paymentOrderService.updateById(payment);
            }
        }
    }

    private void updateAttendance(Long id, Map<String, Object> data) {
        AttendanceRecord entity = attendanceRecordService.getById(id);
        if (entity == null) {
            throw new BizException("考勤记录不存在");
        }
        if (entity.getAttendanceDate() == null || !entity.getAttendanceDate().isEqual(LocalDate.now())) {
            throw new BizException("仅可操作当天的考勤记录");
        }
        Integer status = resolveAttendanceStatus(data.get("status"));
        if (status == null) {
            throw new BizException("考勤状态无效");
        }
        Integer current = entity.getStatus();
        validateAttendanceTransition(current, status, getString(data, "remark"));
        entity.setStatus(status);
        if (data.containsKey("remark")) {
            entity.setRemark(getString(data, "remark"));
        }
        if (AttendanceStatus.CHECKED_IN.getCode().equals(status) && entity.getCheckInTime() == null) {
            entity.setCheckInTime(LocalDateTime.now());
        }
        if (AttendanceStatus.ABNORMAL.getCode().equals(status)
                || AttendanceStatus.PENDING.getCode().equals(status)
                || AttendanceStatus.ABSENT.getCode().equals(status)
                || AttendanceStatus.LEAVE.getCode().equals(status)
                || AttendanceStatus.SICK_LEAVE.getCode().equals(status)) {
            if (AttendanceStatus.ABNORMAL.getCode().equals(status)
                    || AttendanceStatus.PENDING.getCode().equals(status)) {
                entity.setCheckInTime(null);
            }
        }
        attendanceRecordService.updateById(entity);
        StudentProfile student = studentProfileService.getById(entity.getStudentId());
        if (student != null) {
            if (AttendanceStatus.CHECKED_IN.getCode().equals(status)) {
                student.setStatus(1);
                studentProfileService.updateById(student);
            } else if (AttendanceStatus.CHECKED_OUT.getCode().equals(status)) {
                student.setStatus(2);
                studentProfileService.updateById(student);
            }
        }
    }

    private void updateTransfer(Long id, Map<String, Object> data) {
        PickupRequest entity = pickupRequestService.getById(id);
        if (entity == null) {
            throw new BizException("接送记录不存在");
        }
        Integer status = resolvePickupStatus(data.get("status"));
        if (status == null) {
            throw new BizException("接送状态无效");
        }
        entity.setStatus(status);
        if (data.containsKey("remark")) {
            entity.setRemark(getString(data, "remark"));
        }
        pickupRequestService.updateById(entity);
    }

    private void updateLeave(Long id, Map<String, Object> data) {
        LeaveRequest request = leaveRequestService.getById(id);
        if (request == null) {
            throw new BizException("请假记录不存在");
        }
        Integer targetStatus = resolveLeaveStatus(data.get("status"));
        Boolean approved = getBoolean(data, "approved");
        if (approved != null) {
            targetStatus = approved ? LeaveStatus.APPROVED.getCode() : LeaveStatus.REJECTED.getCode();
        }
        if (targetStatus == null) {
            throw new BizException("请假审批状态无效");
        }
        if (!LeaveStatus.PENDING.getCode().equals(request.getStatus())) {
            throw new BizException("仅待审批请假可操作");
        }
        if (!LeaveStatus.APPROVED.getCode().equals(targetStatus)
                && !LeaveStatus.REJECTED.getCode().equals(targetStatus)) {
            throw new BizException("管理端仅支持通过或驳回");
        }
        boolean pass = LeaveStatus.APPROVED.getCode().equals(targetStatus);
        String approveRemark = data.containsKey("approveRemark")
                ? getString(data, "approveRemark")
                : (pass ? "管理端审批通过" : "管理端审批驳回");
        request.setStatus(targetStatus);
        request.setApproveRemark(approveRemark);
        request.setApproveTime(LocalDateTime.now());
        leaveRequestService.updateById(request);

        LeaveApprovalLog log = new LeaveApprovalLog();
        log.setLeaveId(request.getId());
        log.setOperatorId(0L);
        log.setAction(pass ? 1 : 2);
        log.setRemark(approveRemark);
        leaveApprovalLogService.save(log);

        StudentProfile student = studentProfileService.getById(request.getStudentId());
        String studentName = student == null ? "学员" : student.getName();
        if (pass && student != null && student.getClassId() != null) {
            LocalDate date = request.getStartTime() == null ? LocalDate.now() : request.getStartTime().toLocalDate();
            hostingAttendanceBizService.markLeave(student, student.getClassId(), null, date,
                    request.getId(), request.getLeaveType());
            hostingAttendanceEventService.record(student.getId(), student.getClassId(), date,
                    AttendanceEventType.LEAVE_APPROVE, "请假审批通过",
                    studentName + " 的请假申请已通过（管理端）", "leave", request.getId(),
                    null, HostingRoleType.TEACHER);
        } else if (!pass) {
            hostingAttendanceEventService.record(request.getStudentId(),
                    student == null ? null : student.getClassId(),
                    request.getStartTime() == null ? LocalDate.now() : request.getStartTime().toLocalDate(),
                    AttendanceEventType.LEAVE_REJECT, "请假审批拒绝",
                    studentName + " 的请假申请已被拒绝（管理端）", "leave", request.getId(),
                    null, HostingRoleType.TEACHER);
        }
        String title = pass ? "请假审批通过" : "请假审批拒绝";
        String content = pass
                ? studentName + " 的请假申请已通过"
                : studentName + " 的请假申请已被拒绝";
        hostingNotificationService.send(request.getParentUserId(), request.getStudentId(),
                HostingRoleType.PARENT.getCode(), MessageType.LEAVE.getCode(), title, content,
                "leave", request.getId(), "/pages/message/index");
    }

    private int resolvePickupOvertimeMinutes(PickupRequest entity) {
        if (entity == null || entity.getClassId() == null) {
            return 0;
        }
        LocalDateTime baseTime = entity.getRequestTime() == null ? LocalDateTime.now() : entity.getRequestTime();
        int overtime = hostingClassScheduleService.calculateOvertimeMinutes(entity.getClassId(), baseTime);
        return Math.max(overtime, 0);
    }

    private void validateAttendanceTransition(Integer current, Integer target, String remark) {
        if (Objects.equals(current, target)) {
            return;
        }
        String text = StringUtils.defaultString(remark);
        boolean cancelAction = text.contains("取消签到");
        boolean checkinAction = text.contains("前台补签");
        boolean leaveAction = text.contains("家长请假");
        if (cancelAction && !AttendanceStatus.CHECKED_IN.getCode().equals(current)) {
            throw new BizException("仅「已签到」可取消签到");
        }
        if (checkinAction && (AttendanceStatus.CHECKED_IN.getCode().equals(current)
                || AttendanceStatus.CHECKED_OUT.getCode().equals(current))) {
            throw new BizException("当前状态不可再签到");
        }
        if (leaveAction && (AttendanceStatus.CHECKED_IN.getCode().equals(current)
                || AttendanceStatus.CHECKED_OUT.getCode().equals(current)
                || AttendanceStatus.LEAVE.getCode().equals(current)
                || AttendanceStatus.SICK_LEAVE.getCode().equals(current))) {
            throw new BizException("当前状态不可请假，请先取消签到或通过「修改状态」调整");
        }
    }

    private Integer resolveAttendanceStatus(Object status) {
        if (status == null) {
            return null;
        }
        if (status instanceof Number) {
            return ((Number) status).intValue();
        }
        String text = String.valueOf(status).trim();
        if ("已签到".equals(text) || "已入托".equals(text) || "签到".equals(text) || "在校".equals(text)) {
            return AttendanceStatus.CHECKED_IN.getCode();
        }
        if ("请假".equals(text) || "请假中".equals(text)) {
            return AttendanceStatus.LEAVE.getCode();
        }
        if ("病假".equals(text)) {
            return AttendanceStatus.SICK_LEAVE.getCode();
        }
        if ("异常".equals(text) || "取消签到".equals(text)) {
            return AttendanceStatus.ABNORMAL.getCode();
        }
        if ("待签到".equals(text) || "未入托".equals(text)) {
            return AttendanceStatus.PENDING.getCode();
        }
        if ("已离校".equals(text) || "已接走".equals(text)) {
            return AttendanceStatus.CHECKED_OUT.getCode();
        }
        if ("缺勤".equals(text)) {
            return AttendanceStatus.ABSENT.getCode();
        }
        try {
            return Integer.parseInt(text);
        } catch (Exception ex) {
            return null;
        }
    }

    private Integer resolvePickupStatus(Object status) {
        if (status == null) {
            return null;
        }
        if (status instanceof Number) {
            return ((Number) status).intValue();
        }
        String text = String.valueOf(status).trim();
        if ("待接送".equals(text)) {
            return PickupStatus.PENDING.getCode();
        }
        if ("已接走".equals(text) || "已核验".equals(text)) {
            return PickupStatus.VERIFIED.getCode();
        }
        if ("异常".equals(text) || "已拒绝".equals(text)) {
            return PickupStatus.REJECTED.getCode();
        }
        if ("已过期".equals(text)) {
            return PickupStatus.EXPIRED.getCode();
        }
        try {
            return Integer.parseInt(text);
        } catch (Exception ex) {
            return null;
        }
    }

    private Integer resolveLeaveStatus(Object status) {
        if (status == null) {
            return null;
        }
        if (status instanceof Number) {
            return ((Number) status).intValue();
        }
        String text = String.valueOf(status).trim();
        if ("待审批".equals(text)) {
            return LeaveStatus.PENDING.getCode();
        }
        if ("已通过".equals(text) || "通过".equals(text)) {
            return LeaveStatus.APPROVED.getCode();
        }
        if ("已拒绝".equals(text) || "驳回".equals(text) || "已驳回".equals(text)) {
            return LeaveStatus.REJECTED.getCode();
        }
        if ("已取消".equals(text)) {
            return LeaveStatus.CANCELLED.getCode();
        }
        try {
            return Integer.parseInt(text);
        } catch (Exception ex) {
            return null;
        }
    }

    private String leaveStatusText(Integer status) {
        if (LeaveStatus.PENDING.getCode().equals(status)) {
            return "待审批";
        }
        if (LeaveStatus.APPROVED.getCode().equals(status)) {
            return "已通过";
        }
        if (LeaveStatus.REJECTED.getCode().equals(status)) {
            return "已拒绝";
        }
        if (LeaveStatus.CANCELLED.getCode().equals(status)) {
            return "已取消";
        }
        return "未知";
    }

    private String leaveTypeText(Integer leaveType) {
        if (LeaveType.PERSONAL.getCode().equals(leaveType)) {
            return "事假";
        }
        if (LeaveType.SICK.getCode().equals(leaveType)) {
            return "病假";
        }
        if (LeaveType.OTHER.getCode().equals(leaveType)) {
            return "其他";
        }
        return "事假";
    }

    private Boolean getBoolean(Map<String, Object> data, String key) {
        Object value = data.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        String text = String.valueOf(value).trim();
        if ("true".equalsIgnoreCase(text) || "1".equals(text) || "是".equals(text) || "通过".equals(text)) {
            return true;
        }
        if ("false".equalsIgnoreCase(text) || "0".equals(text) || "否".equals(text) || "驳回".equals(text)) {
            return false;
        }
        return null;
    }

    private List<TeacherProfile> filterTeachers(AdminEduPageBo bo) {
        LambdaQueryWrapper<TeacherProfile> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(bo.getInstitutionId() != null, TeacherProfile::getInstitutionId, bo.getInstitutionId());
        if (StringUtils.isNotBlank(bo.getSchoolName())) {
            List<Long> ids = institutionIdsByName(bo.getSchoolName());
            wrapper.in(!ids.isEmpty(), TeacherProfile::getInstitutionId, ids);
        }
        wrapper.like(StringUtils.isNotBlank(bo.getTeacherName()), TeacherProfile::getName, bo.getTeacherName());
        wrapper.like(StringUtils.isNotBlank(bo.getPhone()), TeacherProfile::getPhone, bo.getPhone());
        wrapper.orderByDesc(TeacherProfile::getId);
        List<TeacherProfile> teachers = teacherProfileService.list(wrapper);
        List<Long> managedCampus = adminHostingPermissionHelper.getManagedCampusIds();
        if (!adminHostingPermissionHelper.isSuperAdmin() && !managedCampus.isEmpty()) {
            teachers = teachers.stream()
                    .filter(t -> t.getCampusId() == null || managedCampus.contains(t.getCampusId()))
                    .collect(Collectors.toList());
        }
        if (StringUtils.isNotBlank(bo.getKeyword())) {
            teachers = teachers.stream().filter(t -> {
                UserEntity user = userService.getById(t.getUserId());
                return user != null && StringUtils.contains(user.getUserName(), bo.getKeyword());
            }).collect(Collectors.toList());
        }
        if (bo.getStatus() != null) {
            teachers = teachers.stream().filter(t -> {
                HostingUserRole role = hostingUserRoleService.getOne(new LambdaQueryWrapper<HostingUserRole>()
                        .eq(HostingUserRole::getUserId, t.getUserId())
                        .eq(HostingUserRole::getRoleType, HostingConstant.ROLE_TEACHER).last("limit 1"));
                return Objects.equals(AdminHostingConvertHelper.adminStatus(role == null ? 1 : role.getStatus()), bo.getStatus());
            }).collect(Collectors.toList());
        }
        return teachers;
    }

    private List<OrgClass> filterClasses(AdminEduPageBo bo) {
        LambdaQueryWrapper<OrgClass> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(bo.getInstitutionId() != null, OrgClass::getInstitutionId, bo.getInstitutionId());
        if (StringUtils.isNotBlank(bo.getSchoolName())) {
            List<Long> ids = institutionIdsByName(bo.getSchoolName());
            wrapper.in(!ids.isEmpty(), OrgClass::getInstitutionId, ids);
        }
        wrapper.eq(bo.getGradeId() != null, OrgClass::getGradeId, bo.getGradeId());
        wrapper.like(StringUtils.isNotBlank(bo.getClassName()), OrgClass::getName, bo.getClassName());
        if (bo.getStatus() != null) {
            wrapper.eq(OrgClass::getStatus, convertClassStatus(bo.getStatus()));
        }
        wrapper.orderByDesc(OrgClass::getId);
        List<OrgClass> classes = orgClassService.list(wrapper);
        List<Long> managedCampus = adminHostingPermissionHelper.getManagedCampusIds();
        if (!adminHostingPermissionHelper.isSuperAdmin() && !managedCampus.isEmpty()) {
            classes = classes.stream()
                    .filter(c -> c.getCampusId() == null || managedCampus.contains(c.getCampusId()))
                    .collect(Collectors.toList());
        }
        if (StringUtils.isNotBlank(bo.getTeacherName())) {
            classes = classes.stream().filter(c -> StringUtils.contains(teacherNameByClassId(c.getId()), bo.getTeacherName())).collect(Collectors.toList());
        }
        return classes;
    }

    private List<StudentProfile> filterStudents(AdminEduPageBo bo) {
        LambdaQueryWrapper<StudentProfile> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.isNotBlank(bo.getStudentName()), StudentProfile::getName, bo.getStudentName());
        wrapper.eq(bo.getClassId() != null, StudentProfile::getClassId, bo.getClassId());
        if (StringUtils.isNotBlank(bo.getClassName())) {
            OrgClass clazz = resolveClassByName(bo.getClassName());
            if (clazz != null) {
                wrapper.eq(StudentProfile::getClassId, clazz.getId());
            }
        }
        Long institutionId = bo.getInstitutionId() != null ? bo.getInstitutionId() : bo.getSchoolId();
        if (institutionId != null) {
            wrapper.eq(StudentProfile::getInstitutionId, institutionId);
        }
        if (StringUtils.isNotBlank(bo.getPhone())) {
            String phone = bo.getPhone().trim();
            List<Long> studentIds = studentGuardianService.list(new LambdaQueryWrapper<StudentGuardian>()
                            .eq(StudentGuardian::getPhone, phone)
                            .eq(StudentGuardian::getStatus, HostingConstant.STATUS_NORMAL))
                    .stream()
                    .map(StudentGuardian::getStudentId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());
            if (studentIds.isEmpty()) {
                List<Long> parentUserIds = parentProfileService.list(new LambdaQueryWrapper<ParentProfile>()
                                .eq(ParentProfile::getPhone, phone))
                        .stream()
                        .map(ParentProfile::getUserId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toList());
                if (!parentUserIds.isEmpty()) {
                    studentIds = studentParentRelationService.list(new LambdaQueryWrapper<StudentParentRelation>()
                                    .in(StudentParentRelation::getParentUserId, parentUserIds))
                            .stream()
                            .map(StudentParentRelation::getStudentId)
                            .filter(Objects::nonNull)
                            .distinct()
                            .collect(Collectors.toList());
                }
            }
            if (studentIds.isEmpty()) {
                return Collections.emptyList();
            }
            wrapper.in(StudentProfile::getId, studentIds);
        }
        if (bo.getStatus() != null) {
            wrapper.eq(StudentProfile::getStatus, AdminHostingConvertHelper.toAdminStatus(bo.getStatus()));
        }
        wrapper.orderByDesc(StudentProfile::getId);
        List<StudentProfile> students = studentProfileService.list(wrapper);
        List<Long> managedCampus = adminHostingPermissionHelper.getManagedCampusIds();
        if (!adminHostingPermissionHelper.isSuperAdmin() && !managedCampus.isEmpty()) {
            students = students.stream()
                    .filter(s -> s.getCampusId() == null || managedCampus.contains(s.getCampusId()))
                    .collect(Collectors.toList());
        }
        return students;
    }

    private List<HomeworkTask> filterHomework(AdminEduPageBo bo) {
        LambdaQueryWrapper<HomeworkTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StringUtils.isNotBlank(bo.getSubject()), HomeworkTask::getSubject, bo.getSubject());
        wrapper.eq(bo.getClassId() != null, HomeworkTask::getClassId, bo.getClassId());
        if (StringUtils.isNotBlank(bo.getClassName())) {
            OrgClass clazz = resolveClassByName(bo.getClassName());
            wrapper.eq(clazz != null, HomeworkTask::getClassId, clazz == null ? null : clazz.getId());
        }
        applyTimeRange(wrapper, HomeworkTask::getCreateTime, bo.getStartTime(), bo.getEndTime());
        return homeworkTaskService.list(wrapper);
    }

    private LambdaQueryWrapper<AttendanceRecord> buildAttendanceWrapper(AdminEduPageBo bo) {
        LambdaQueryWrapper<AttendanceRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(bo.getStudentId() != null, AttendanceRecord::getStudentId, bo.getStudentId());
        wrapper.eq(bo.getStatus() != null, AttendanceRecord::getStatus, bo.getStatus());
        if (StringUtils.isNotBlank(bo.getStudentName())) {
            List<Long> studentIds = studentProfileService.list(new LambdaQueryWrapper<StudentProfile>()
                            .like(StudentProfile::getName, bo.getStudentName()))
                    .stream().map(StudentProfile::getId).collect(Collectors.toList());
            wrapper.in(!studentIds.isEmpty(), AttendanceRecord::getStudentId, studentIds);
            if (studentIds.isEmpty()) {
                wrapper.eq(AttendanceRecord::getId, -1L);
            }
        }
        if (StringUtils.isNotBlank(bo.getClassName())) {
            OrgClass clazz = resolveClassByName(bo.getClassName());
            wrapper.eq(clazz != null, AttendanceRecord::getClassId, clazz == null ? null : clazz.getId());
        }
        if (StringUtils.isNotBlank(bo.getStartTime())) {
            wrapper.ge(AttendanceRecord::getAttendanceDate, parseToLocalDate(bo.getStartTime()));
        }
        if (StringUtils.isNotBlank(bo.getEndTime())) {
            wrapper.le(AttendanceRecord::getAttendanceDate, parseToLocalDate(bo.getEndTime()));
        }
        wrapper.orderByDesc(AttendanceRecord::getAttendanceDate).orderByDesc(AttendanceRecord::getId);
        return wrapper;
    }

    private LambdaQueryWrapper<BillOrder> buildBillOrderWrapper(AdminEduPageBo bo, Long institutionId) {
        LambdaQueryWrapper<BillOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(institutionId != null, BillOrder::getInstitutionId, institutionId);
        wrapper.like(StringUtils.isNotBlank(bo.getOrderNo()), BillOrder::getBillNo, bo.getOrderNo());
        wrapper.like(StringUtils.isNotBlank(bo.getProjectName()), BillOrder::getTitle, bo.getProjectName());
        if (StringUtils.isNotBlank(bo.getPayUser()) || StringUtils.isNotBlank(bo.getPhone())) {
            LambdaQueryWrapper<ParentProfile> parentWrapper = new LambdaQueryWrapper<>();
            parentWrapper.like(StringUtils.isNotBlank(bo.getPayUser()), ParentProfile::getName, bo.getPayUser());
            parentWrapper.like(StringUtils.isNotBlank(bo.getPhone()), ParentProfile::getPhone, bo.getPhone());
            List<Long> userIds = parentProfileService.list(parentWrapper).stream().map(ParentProfile::getUserId).collect(Collectors.toList());
            wrapper.in(!userIds.isEmpty(), BillOrder::getParentUserId, userIds);
            if (userIds.isEmpty() && (StringUtils.isNotBlank(bo.getPayUser()) || StringUtils.isNotBlank(bo.getPhone()))) {
                wrapper.eq(BillOrder::getId, -1);
            }
        }
        if (StringUtils.isNotBlank(bo.getKeyword()) && bo.getStatus() == null) {
            // status filter via keyword for orders module uses Chinese labels in frontend
        }
        applyTimeRange(wrapper, BillOrder::getCreateTime, bo.getStartTime(), bo.getEndTime());
        wrapper.orderByDesc(BillOrder::getId);
        return wrapper;
    }

    private Long resolveInstitutionId(AdminEduPageBo bo) {
        if (bo.getInstitutionId() != null) {
            return bo.getInstitutionId();
        }
        if (bo.getSchoolId() != null) {
            return bo.getSchoolId();
        }
        if (bo.getParentId() != null) {
            return bo.getParentId();
        }
        if (StringUtils.isNotBlank(bo.getRelationValue())) {
            OrgInstitution school = resolveSchoolByName(bo.getRelationValue());
            if (school != null) {
                return school.getId();
            }
        }
        throw new BizException("缺少机构ID");
    }

    private Long resolveInstitutionIdFromData(Map<String, Object> data) {
        Long schoolId = getLong(data, "schoolId");
        if (schoolId == null) {
            schoolId = getLong(data, "parentId");
        }
        if (schoolId != null) {
            return schoolId;
        }
        OrgInstitution school = resolveSchoolByName(getString(data, "schoolName"));
        return school == null ? null : school.getId();
    }

    private TeacherProfile resolveTeacher(AdminEduPageBo bo) {
        if (bo.getTeacherId() != null) {
            return teacherProfileService.getById(bo.getTeacherId());
        }
        if (bo.getParentId() != null) {
            return teacherProfileService.getById(bo.getParentId());
        }
        if (StringUtils.isNotBlank(bo.getRelationValue())) {
            return teacherProfileService.getOne(new LambdaQueryWrapper<TeacherProfile>()
                    .eq(TeacherProfile::getName, bo.getRelationValue()).last("limit 1"));
        }
        throw new BizException("缺少教师信息");
    }

    private Long resolveClassId(AdminEduPageBo bo) {
        if (bo.getClassId() != null) {
            return bo.getClassId();
        }
        if (bo.getParentId() != null) {
            return bo.getParentId();
        }
        if (StringUtils.isNotBlank(bo.getRelationValue())) {
            OrgClass clazz = resolveClassByName(bo.getRelationValue());
            return clazz == null ? null : clazz.getId();
        }
        throw new BizException("缺少班级信息");
    }

    private StudentProfile resolveStudent(AdminEduPageBo bo) {
        if (bo.getStudentId() != null) {
            return studentProfileService.getById(bo.getStudentId());
        }
        if (bo.getParentId() != null) {
            return studentProfileService.getById(bo.getParentId());
        }
        if (StringUtils.isNotBlank(bo.getRelationValue())) {
            return studentProfileService.getOne(new LambdaQueryWrapper<StudentProfile>()
                    .eq(StudentProfile::getName, bo.getRelationValue()).last("limit 1"));
        }
        throw new BizException("缺少学员信息");
    }

    private ParentProfile resolveParent(AdminEduPageBo bo) {
        if (bo.getParentId() != null) {
            return parentProfileService.getById(bo.getParentId());
        }
        if (StringUtils.isNotBlank(bo.getRelationValue())) {
            return parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                    .eq(ParentProfile::getName, bo.getRelationValue()).last("limit 1"));
        }
        throw new BizException("缺少家长信息");
    }

    private OrgInstitution resolveSchoolByName(String schoolName) {
        if (StringUtils.isBlank(schoolName)) {
            return null;
        }
        return orgInstitutionService.getOne(new LambdaQueryWrapper<OrgInstitution>()
                .eq(OrgInstitution::getName, schoolName).last("limit 1"));
    }

    private OrgClass resolveClassByName(String className) {
        if (StringUtils.isBlank(className)) {
            return null;
        }
        return orgClassService.getOne(new LambdaQueryWrapper<OrgClass>()
                .eq(OrgClass::getName, className).last("limit 1"));
    }

    private List<Long> institutionIdsByName(String schoolName) {
        return orgInstitutionService.list(new LambdaQueryWrapper<OrgInstitution>()
                        .like(OrgInstitution::getName, schoolName))
                .stream().map(OrgInstitution::getId).collect(Collectors.toList());
    }

    private List<Long> classIdsByTeacherUserId(Long teacherUserId) {
        List<Long> classIds = teacherClassRelationService.list(new LambdaQueryWrapper<TeacherClassRelation>()
                        .eq(TeacherClassRelation::getTeacherUserId, teacherUserId))
                .stream().map(TeacherClassRelation::getClassId).filter(Objects::nonNull).distinct()
                .collect(Collectors.toList());
        if (classIds.isEmpty()) {
            return classIds;
        }
        // 过滤已删班级残留关系，避免合并绑定时误报「班级信息不存在」
        Set<Long> existing = orgClassService.listByIds(classIds).stream()
                .map(OrgClass::getId).collect(Collectors.toSet());
        if (existing.size() != classIds.size()) {
            List<Long> orphans = classIds.stream().filter(id -> !existing.contains(id)).collect(Collectors.toList());
            if (!orphans.isEmpty()) {
                teacherClassRelationService.remove(new LambdaQueryWrapper<TeacherClassRelation>()
                        .eq(TeacherClassRelation::getTeacherUserId, teacherUserId)
                        .in(TeacherClassRelation::getClassId, orphans));
            }
        }
        return classIds.stream().filter(existing::contains).collect(Collectors.toList());
    }

    /**
     * 班级表单绑教师：仅增量加入目标班级，不清空该教师其它班级（可跨机构）。
     */
    private void bindTeacherClassMerged(Long teacherUserId, Long classId) {
        if (teacherUserId == null || classId == null) {
            return;
        }
        OrgClass clazz = orgClassService.getById(classId);
        if (clazz == null) {
            throw new BizException(HostingError.CLASS_NOT_FOUND);
        }
        TeacherClassRelation existed = teacherClassRelationService.getOne(new LambdaQueryWrapper<TeacherClassRelation>()
                .eq(TeacherClassRelation::getTeacherUserId, teacherUserId)
                .eq(TeacherClassRelation::getClassId, classId)
                .last("limit 1"));
        if (existed == null) {
            boolean hasHead = teacherClassRelationService.count(new LambdaQueryWrapper<TeacherClassRelation>()
                    .eq(TeacherClassRelation::getClassId, classId)
                    .eq(TeacherClassRelation::getIsHead, 1)) > 0;
            TeacherClassRelation relation = new TeacherClassRelation();
            relation.setTeacherUserId(teacherUserId);
            relation.setClassId(classId);
            relation.setIsHead(hasHead ? 0 : 1);
            teacherClassRelationService.save(relation);
        }
        TeacherProfile profile = teacherProfileService.getOne(new LambdaQueryWrapper<TeacherProfile>()
                .eq(TeacherProfile::getUserId, teacherUserId).last("limit 1"));
        if (profile != null) {
            if (profile.getInstitutionId() == null) {
                profile.setInstitutionId(clazz.getInstitutionId());
            }
            if (profile.getCampusId() == null) {
                profile.setCampusId(clazz.getCampusId());
            }
            if (profile.getCurrentClassId() == null) {
                profile.setCurrentClassId(classId);
            }
            teacherProfileService.updateById(profile);
        }
    }

    private List<Long> studentIdsByParentUserId(Long parentUserId) {
        if (parentUserId == null) {
            return new ArrayList<>();
        }
        return studentParentRelationService.list(new LambdaQueryWrapper<StudentParentRelation>()
                        .eq(StudentParentRelation::getParentUserId, parentUserId))
                .stream().map(StudentParentRelation::getStudentId).filter(Objects::nonNull).collect(Collectors.toList());
    }

    private List<Map<String, Object>> childrenBriefByParent(ParentProfile parent) {
        if (parent == null) {
            return new ArrayList<>();
        }
        LinkedHashSet<Long> studentIds = new LinkedHashSet<>(studentIdsByParentUserId(parent.getUserId()));
        // 兼容仅有监护人手机号关联、尚未写入亲子关系表的历史数据
        String phone = StringUtils.trimToEmpty(parent.getPhone());
        if (StringUtils.isNotBlank(phone)) {
            studentGuardianService.list(new LambdaQueryWrapper<StudentGuardian>()
                            .eq(StudentGuardian::getPhone, phone)
                            .and(w -> w.eq(StudentGuardian::getStatus, HostingConstant.STATUS_NORMAL)
                                    .or()
                                    .isNull(StudentGuardian::getStatus)))
                    .stream()
                    .map(StudentGuardian::getStudentId)
                    .filter(Objects::nonNull)
                    .forEach(studentIds::add);
        }
        if (studentIds.isEmpty()) {
            return new ArrayList<>();
        }
        return studentProfileService.listByIds(studentIds).stream()
                .filter(Objects::nonNull)
                .map(student -> {
                    Map<String, Object> child = new LinkedHashMap<>();
                    child.put("studentId", student.getId());
                    child.put("id", student.getId());
                    child.put("studentName", student.getName());
                    child.put("avatar", student.getAvatar());
                    child.put("sex", student.getSex());
                    child.put("schoolName", institutionName(student.getInstitutionId()));
                    child.put("gradeName", student.getGrade());
                    child.put("className", className(student.getClassId()));
                    child.put("studentNo", student.getStudentNo());
                    child.put("packageName", StringUtils.defaultString(student.getPackageName()));
                    child.put("contractExpire", student.getContractExpire() == null ? "" : student.getContractExpire().toString());
                    child.put("status", AdminHostingConvertHelper.adminStatus(student.getStatus()));
                    return child;
                }).collect(Collectors.toList());
    }

    private String institutionName(Long institutionId) {
        if (institutionId == null) {
            return "";
        }
        OrgInstitution institution = orgInstitutionService.getById(institutionId);
        return institution == null ? "" : institution.getName();
    }

    private String campusName(Long campusId) {
        if (campusId == null) {
            return "";
        }
        OrgCampus campus = orgCampusService.getById(campusId);
        return campus == null ? "" : campus.getName();
    }

    private String className(Long classId) {
        if (classId == null) {
            return "";
        }
        OrgClass clazz = orgClassService.getById(classId);
        return clazz == null ? "" : clazz.getName();
    }

    private String teacherNameByClassId(Long classId) {
        if (classId == null) {
            return "";
        }
        return hostingOrgBindService.listTeachersByClassId(classId).stream()
                .map(ClassTeacherBriefVo::getTeacherName)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.joining("、"));
    }

    private ParentProfile parentByStudentId(Long studentId) {
        if (studentId == null) {
            return null;
        }
        StudentParentRelation relation = studentParentRelationService.getOne(new LambdaQueryWrapper<StudentParentRelation>()
                .eq(StudentParentRelation::getStudentId, studentId)
                .orderByDesc(StudentParentRelation::getIsPrimary)
                .orderByAsc(StudentParentRelation::getId)
                .last("limit 1"));
        if (relation == null || relation.getParentUserId() == null) {
            return null;
        }
        return parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                .eq(ParentProfile::getUserId, relation.getParentUserId()).last("limit 1"));
    }

    private StudentGuardian primaryGuardianByStudentId(Long studentId) {
        if (studentId == null) {
            return null;
        }
        return studentGuardianService.getOne(new LambdaQueryWrapper<StudentGuardian>()
                .eq(StudentGuardian::getStudentId, studentId)
                .eq(StudentGuardian::getStatus, HostingConstant.STATUS_NORMAL)
                .orderByAsc(StudentGuardian::getId)
                .last("limit 1"), false);
    }

    private String parentNameByStudentId(Long studentId) {
        ParentProfile parent = parentByStudentId(studentId);
        if (parent != null && StringUtils.isNotBlank(parent.getName())) {
            return parent.getName();
        }
        StudentGuardian guardian = primaryGuardianByStudentId(studentId);
        return guardian == null ? "" : StringUtils.defaultString(guardian.getName());
    }

    private String parentPhoneByStudentId(Long studentId) {
        ParentProfile parent = parentByStudentId(studentId);
        if (parent != null && StringUtils.isNotBlank(parent.getPhone())) {
            return parent.getPhone();
        }
        StudentGuardian guardian = primaryGuardianByStudentId(studentId);
        return guardian == null ? "" : StringUtils.defaultString(guardian.getPhone());
    }

    private String attendanceStatusText(Integer status) {
        if (status == null) {
            return "待签到";
        }
        if (Objects.equals(status, AttendanceStatus.PENDING.getCode())) {
            return "待签到";
        }
        if (Objects.equals(status, AttendanceStatus.CHECKED_IN.getCode())) {
            return "已签到";
        }
        if (Objects.equals(status, AttendanceStatus.CHECKED_OUT.getCode())) {
            return "已离校";
        }
        if (Objects.equals(status, AttendanceStatus.LEAVE.getCode())) {
            return "请假中";
        }
        if (Objects.equals(status, AttendanceStatus.SICK_LEAVE.getCode())) {
            return "病假";
        }
        if (Objects.equals(status, AttendanceStatus.ABSENT.getCode())) {
            return "缺勤";
        }
        if (Objects.equals(status, AttendanceStatus.ABNORMAL.getCode())) {
            return "异常";
        }
        return "待签到";
    }

    private String pickupStatusText(Integer status) {
        if (Objects.equals(status, 1)) {
            return "待接送";
        }
        if (Objects.equals(status, 2)) {
            return "已接走";
        }
        return "异常";
    }

    private String verifyMethodText(Integer method) {
        if (method == null) {
            return "接送码";
        }
        if (Objects.equals(method, VerifyMethod.QRCODE.getCode())) {
            return "二维码";
        }
        if (Objects.equals(method, VerifyMethod.MANUAL.getCode())
                || Objects.equals(method, VerifyMethod.FACE.getCode())) {
            return "人工核验";
        }
        if (Objects.equals(method, VerifyMethod.TEMP_CODE.getCode())) {
            return "临时授权码";
        }
        return "短信核验";
    }

    private String billStatusText(Integer status) {
        if (Objects.equals(status, 3)) {
            return "已支付";
        }
        if (Objects.equals(status, 5)) {
            return "已退款";
        }
        return "待支付";
    }

    private <T> void applyTimeRange(LambdaQueryWrapper<T> wrapper, com.baomidou.mybatisplus.core.toolkit.support.SFunction<T, ?> column,
                                    String startTime, String endTime) {
        if (StringUtils.isNotBlank(startTime)) {
            wrapper.ge(column, parseFlexibleDateTime(startTime, false));
        }
        if (StringUtils.isNotBlank(endTime)) {
            wrapper.le(column, parseFlexibleDateTime(endTime, true));
        }
    }

    /**
     * 兼容管理端日期选择器（yyyy-MM-dd）与完整时间（yyyy-MM-dd HH:mm:ss）。
     * endOfDay=true 时，纯日期按当天 23:59:59 闭区间。
     */
    private LocalDateTime parseFlexibleDateTime(String value, boolean endOfDay) {
        String text = StringUtils.trim(value);
        if (text == null) {
            throw new BizException("时间格式错误");
        }
        if (text.length() == 10) {
            LocalDate date = LocalDate.parse(text);
            return endOfDay ? date.atTime(23, 59, 59) : date.atStartOfDay();
        }
        if (text.length() == 16) {
            // yyyy-MM-dd HH:mm
            return LocalDateTime.parse(text + ":00", DATE_TIME);
        }
        return LocalDateTime.parse(text, DATE_TIME);
    }

    private LocalDate parseToLocalDate(String value) {
        String text = StringUtils.trim(value);
        if (text.length() >= 10) {
            return LocalDate.parse(text.substring(0, 10));
        }
        return LocalDate.parse(text);
    }

        /**
     * to Page Vo
     */
private <T> AdminPageVo toPageVo(IPage<T> page, Function<T, Map<String, Object>> mapper) {
        List<Map<String, Object>> rows = page.getRecords().stream().map(mapper).collect(Collectors.toList());
        return buildPageVo(rows, page.getTotal());
    }

    private AdminPageVo manualPage(AdminEduPageBo bo, List<Map<String, Object>> rows) {
        Page<Map<String, Object>> page = PageUtil.initPage(bo.getPage(), bo.getLimit());
        IPage<Map<String, Object>> result = PageUtil.manualPage(page, rows);
        return buildPageVo(result.getRecords(), result.getTotal());
    }

    private AdminPageVo buildPageVo(List<Map<String, Object>> rows, long total) {
        AdminPageVo vo = new AdminPageVo();
        vo.setList(rows);
        vo.setTotal(total);
        return vo;
    }

    private AdminPageVo emptyPage() {
        AdminPageVo vo = new AdminPageVo();
        vo.setList(Collections.emptyList());
        vo.setTotal(0);
        return vo;
    }

    private AdminEduPageBo copyBo(AdminEduPageBo bo) {
        AdminEduPageBo copy = new AdminEduPageBo();
        copy.setPage(bo.getPage());
        copy.setLimit(bo.getLimit());
        copy.setModule(bo.getModule());
        copy.setChildModule(bo.getChildModule());
        copy.setSchoolName(bo.getSchoolName());
        copy.setTeacherName(bo.getTeacherName());
        copy.setClassName(bo.getClassName());
        copy.setStudentName(bo.getStudentName());
        copy.setParentName(bo.getParentName());
        copy.setStatus(bo.getStatus());
        copy.setKeyword(bo.getKeyword());
        copy.setConfigType(bo.getConfigType());
        copy.setStartTime(bo.getStartTime());
        copy.setEndTime(bo.getEndTime());
        copy.setInstitutionId(bo.getInstitutionId());
        copy.setTeacherId(bo.getTeacherId());
        copy.setClassId(bo.getClassId());
        copy.setStudentId(bo.getStudentId());
        copy.setParentId(bo.getParentId());
        copy.setHomeworkId(bo.getHomeworkId());
        copy.setMistakeId(bo.getMistakeId());
        copy.setGroupNo(bo.getGroupNo());
        copy.setOrderNo(bo.getOrderNo());
        copy.setProjectName(bo.getProjectName());
        copy.setPayUser(bo.getPayUser());
        copy.setPhone(bo.getPhone());
        copy.setRelationField(bo.getRelationField());
        copy.setRelationValue(bo.getRelationValue());
        copy.setSchoolId(bo.getSchoolId());
        return copy;
    }

    private void requireModule(String module) {
        if (StringUtils.isBlank(module)) {
            throw new BizException("module不能为空");
        }
    }

    private Map<String, Object> requireData(Map<String, Object> data) {
        if (data == null || data.isEmpty()) {
            throw new BizException("data不能为空");
        }
        return data;
    }

    private Integer resolveNoticeType(Map<String, Object> data) {
        Integer noticeType = getInteger(data, "noticeType");
        return noticeType == null ? 1 : noticeType;
    }

    private String getString(Map<String, Object> data, String key) {
        Object value = data.get(key);
        return value == null ? null : String.valueOf(value);
    }

    private Integer getInteger(Map<String, Object> data, String key) {
        Object value = data.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty() || "null".equalsIgnoreCase(text)) {
            return null;
        }
        return Integer.parseInt(text);
    }

    private Long getLong(Map<String, Object> data, String key) {
        Object value = data.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty() || "null".equalsIgnoreCase(text)) {
            return null;
        }
        return Long.parseLong(text);
    }

    private BigDecimal getBigDecimal(Map<String, Object> data, String key) {
        Object value = data.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty() || "null".equalsIgnoreCase(text)) {
            return null;
        }
        return new BigDecimal(text);
    }

    private Integer convertClassStatus(Integer frontendStatus) {
        if (frontendStatus == null) {
            return ClassStatus.ENABLED.getCode();
        }
        return Objects.equals(frontendStatus, 1) ? ClassStatus.ENABLED.getCode() : ClassStatus.DISABLED.getCode();
    }

    @SuppressWarnings("unchecked")
    private void saveClassScheduleFromData(Long classId, Map<String, Object> data) {
        if (classId == null) {
            return;
        }
        Object schedulesObj = data.get("schedules");
        if (schedulesObj instanceof List) {
            List<ClassScheduleVo> schedules = new ArrayList<>();
            for (Object item : (List<?>) schedulesObj) {
                if (item instanceof Map) {
                    Map<String, Object> map = (Map<String, Object>) item;
                    ClassScheduleVo vo = new ClassScheduleVo();
                    vo.setWeekday(getInteger(map, "weekday"));
                    // 兼容 classStartTime / startTime 两种前端字段
                    vo.setClassStartTime(StringUtils.defaultIfBlank(
                            getString(map, "classStartTime"), getString(map, "startTime")));
                    vo.setClassEndTime(StringUtils.defaultIfBlank(
                            getString(map, "classEndTime"), getString(map, "endTime")));
                    vo.setPickupDeadlineTime(getString(map, "pickupDeadlineTime"));
                    vo.setOvertimeMinutes(getInteger(map, "overtimeMinutes"));
                    vo.setStatus(getInteger(map, "status"));
                    schedules.add(vo);
                }
            }
            hostingClassScheduleService.saveSchedules(classId, schedules);
            return;
        }
        String classStartTime = getString(data, "classStartTime");
        if (StringUtils.isBlank(classStartTime)) {
            return;
        }
        List<ClassScheduleVo> defaults = new ArrayList<>();
        for (int weekday = 1; weekday <= 5; weekday++) {
            ClassScheduleVo vo = new ClassScheduleVo();
            vo.setWeekday(weekday);
            vo.setClassStartTime(classStartTime);
            vo.setClassEndTime(getString(data, "classEndTime"));
            vo.setPickupDeadlineTime(getString(data, "pickupDeadlineTime"));
            vo.setOvertimeMinutes(getInteger(data, "overtimeMinutes") == null ? 15 : getInteger(data, "overtimeMinutes"));
            vo.setStatus(1);
            defaults.add(vo);
        }
        hostingClassScheduleService.saveSchedules(classId, defaults);
    }
}
