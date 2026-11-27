package com.sqx.app.hosting.homework.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.bo.HomeworkFileBo;
import com.sqx.app.hosting.domain.bo.HomeworkInfoBo;
import com.sqx.app.hosting.domain.bo.HomeworkPageBo;
import com.sqx.app.hosting.domain.bo.HomeworkSubmitBo;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.domain.vo.HomeworkDetailVo;
import com.sqx.app.hosting.domain.vo.HomeworkFileVo;
import com.sqx.app.hosting.domain.vo.HomeworkVo;
import com.sqx.app.hosting.enums.HomeworkStatus;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.app.hosting.enums.MessageType;
import com.sqx.app.hosting.message.service.HostingNotificationService;
import com.sqx.app.hosting.homework.service.ParentHomeworkService;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.app.hosting.utils.HomeworkAssignScopeHelper;
import com.sqx.app.hosting.utils.HomeworkAttachmentUtil;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.mybatis.utils.PageUtil;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.apache.commons.lang3.StringUtils;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;



/**
 * Parent Homework Service 服务实现。
 */
@Service
public class ParentHomeworkServiceImpl implements ParentHomeworkService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private IHomeworkTaskService iHomeworkTaskService;
    @Resource
    private IHomeworkAssignScopeService iHomeworkAssignScopeService;
    @Resource
    private IHomeworkSubmissionService iHomeworkSubmissionService;
    @Resource
    private IHomeworkSubmissionFileService iHomeworkSubmissionFileService;
    @Resource
    private IHomeworkReviewService iHomeworkReviewService;
    @Resource
    private IStudentProfileService iStudentProfileService;
    @Resource
    private ITeacherProfileService iTeacherProfileService;
    @Resource
    private HostingNotificationService hostingNotificationService;
    @Resource
    private IStudentClassRelationService iStudentClassRelationService;

        /**
     * list
     */
public IPage<HomeworkVo> list(HomeworkPageBo bo) {
        hostingContextHelper.requireParent();
        Long studentId = bo.getStudentId();
        if (Objects.isNull(studentId)) {
            List<Long> ids = hostingContextHelper.getParentStudentIds();
            if (CollectionUtils.isEmpty(ids)) {
                Page<HomeworkTask> empty = PageUtil.initPage(bo.getPage(), bo.getLimit());
                return PageUtil.copyPage(empty, new ArrayList<>());
            }
            studentId = ids.get(0);
        }
        hostingContextHelper.validateParentStudentAccess(studentId);

        StudentProfile student = iStudentProfileService.getById(studentId);
        if (Objects.isNull(student) || Objects.isNull(student.getClassId())) {
            Page<HomeworkTask> empty = PageUtil.initPage(bo.getPage(), bo.getLimit());
            return PageUtil.copyPage(empty, new ArrayList<>());
        }

        Page<HomeworkTask> page = PageUtil.initPage(bo.getPage(), bo.getLimit());
        List<HomeworkTask> assignedTasks = findAssignedHomeworkTasks(studentId, bo);
        long pageNo = page.getCurrent();
        long pageSize = page.getSize();
        int fromIndex = (int) Math.min((pageNo - 1) * pageSize, assignedTasks.size());
        int toIndex = (int) Math.min(fromIndex + pageSize, assignedTasks.size());
        List<HomeworkTask> pageRecords = assignedTasks.subList(fromIndex, toIndex);
        Long finalStudentId = studentId;
        StudentProfile studentProfile = iStudentProfileService.getById(finalStudentId);
        String studentName = studentProfile != null ? studentProfile.getName() : null;
        List<HomeworkVo> voList = pageRecords.stream().map(t -> {
            HomeworkVo vo = toVo(t);
            Integer submissionStatus = getSubmissionStatus(t.getId(), finalStudentId);
            vo.setStudentId(finalStudentId);
            vo.setStudentName(studentName);
            vo.setSubmissionStatus(submissionStatus);
            vo.setSubmitStatusText(resolveParentSubmissionStatusText(submissionStatus));
            return vo;
        }).collect(Collectors.toList());
        Page<HomeworkVo> result = new Page<>(pageNo, pageSize, assignedTasks.size());
        result.setRecords(voList);
        return result;
    }

    private List<HomeworkTask> findAssignedHomeworkTasks(Long studentId, HomeworkPageBo bo) {
        StudentProfile student = iStudentProfileService.getById(studentId);
        if (Objects.isNull(student) || Objects.isNull(student.getClassId())) {
            return new ArrayList<>();
        }
        QueryWrapper<HomeworkTask> qw = new QueryWrapper<>();
        LocalDateTime startTime = parseDateTime(bo.getStartTime(), true);
        LocalDateTime endTime = parseDateTime(bo.getEndTime(), false);
        // 未指定状态：展示进行中 + 已结束（含已批改历史），不展示草稿
        if (Objects.nonNull(bo.getStatus())) {
            qw.lambda()
                    .eq(HomeworkTask::getClassId, student.getClassId())
                    .eq(HomeworkTask::getStatus, bo.getStatus())
                    .ge(startTime != null, HomeworkTask::getDeadline, startTime)
                    .le(endTime != null, HomeworkTask::getDeadline, endTime)
                    .orderByDesc(HomeworkTask::getCreateTime);
        } else {
            qw.lambda()
                    .eq(HomeworkTask::getClassId, student.getClassId())
                    .in(HomeworkTask::getStatus,
                            HomeworkStatus.IN_PROGRESS.getCode(),
                            HomeworkStatus.ENDED.getCode())
                    .ge(startTime != null, HomeworkTask::getDeadline, startTime)
                    .le(endTime != null, HomeworkTask::getDeadline, endTime)
                    .orderByDesc(HomeworkTask::getCreateTime);
        }
        List<HomeworkTask> tasks = iHomeworkTaskService.list(qw);
        if (CollectionUtils.isEmpty(tasks)) {
            return new ArrayList<>();
        }
        Map<Long, List<HomeworkAssignScope>> scopeMap = loadScopeMap(tasks);
        return tasks.stream()
                .filter(task -> isAssignedToStudent(task, studentId, scopeMap.getOrDefault(task.getId(), Collections.emptyList())))
                .collect(Collectors.toList());
    }

        /**
     * detail
     */
public HomeworkDetailVo detail(HomeworkInfoBo bo) {
        hostingContextHelper.requireParent();
        if (Objects.nonNull(bo.getStudentId())) {
            hostingContextHelper.validateParentStudentAccess(bo.getStudentId());
        }
        HomeworkTask task = iHomeworkTaskService.getById(bo.getHomeworkId());
        if (Objects.isNull(task)) {
            throw new BizException(HostingError.HOMEWORK_NOT_FOUND);
        }
        if (Objects.nonNull(bo.getStudentId()) && !isAssignedToStudent(task, bo.getStudentId(), loadScopes(task.getId()))) {
            throw new BizException(HostingError.HOMEWORK_NOT_FOUND);
        }
        return buildDetail(task, bo.getStudentId());
    }

        /**
     * submit
     */
public void submit(HomeworkSubmitBo bo) {
        hostingContextHelper.requireParent();
        hostingContextHelper.validateParentStudentAccess(bo.getStudentId());
        Long parentId = hostingContextHelper.getCurrentUserId();

        HomeworkTask task = iHomeworkTaskService.getById(bo.getHomeworkId());
        if (Objects.isNull(task)) {
            throw new BizException(HostingError.HOMEWORK_NOT_FOUND);
        }
        if (!isAssignedToStudent(task, bo.getStudentId(), loadScopes(task.getId()))) {
            throw new BizException(HostingError.HOMEWORK_NOT_FOUND);
        }
        boolean late = LocalDateTime.now().isAfter(task.getDeadline());
        if (late && !Objects.equals(task.getAllowLateSubmit(), 1)) {
            throw new BizException(HostingError.HOMEWORK_DEADLINE_PASSED);
        }

        QueryWrapper<HomeworkSubmission> sqw = new QueryWrapper<>();
        sqw.lambda()
                .eq(HomeworkSubmission::getHomeworkId, bo.getHomeworkId())
                .eq(HomeworkSubmission::getStudentId, bo.getStudentId())
                .orderByDesc(HomeworkSubmission::getVersion)
                .last("limit 1");
        HomeworkSubmission last = iHomeworkSubmissionService.getOne(sqw);
        int version = Objects.nonNull(last) ? last.getVersion() + 1 : 1;

        HomeworkSubmission submission = new HomeworkSubmission();
        submission.setHomeworkId(bo.getHomeworkId());
        submission.setStudentId(bo.getStudentId());
        submission.setParentUserId(parentId);
        submission.setContent(bo.getContent());
        submission.setVersion(version);
        submission.setStatus(late ? HomeworkStatus.LATE_SUBMITTED.getCode() : HomeworkStatus.SUBMITTED.getCode());
        submission.setSubmitTime(LocalDateTime.now());
        iHomeworkSubmissionService.save(submission);

        if (CollectionUtils.isNotEmpty(bo.getFiles())) {
            for (HomeworkFileBo fileBo : bo.getFiles()) {
                HomeworkSubmissionFile file = new HomeworkSubmissionFile();
                file.setSubmissionId(submission.getId());
                file.setFileType(fileBo.getFileType());
                file.setFileUrl(fileBo.getFileUrl());
                iHomeworkSubmissionFileService.save(file);
            }
        }
        hostingNotificationService.notifyTeachersByStudent(bo.getStudentId(), MessageType.HOMEWORK.getCode(),
                "作业已提交", task.getTitle(), "homework", task.getId(),
                "/packageWork/pages/homework/detail?homeworkId=" + task.getId() + "&studentId=" + bo.getStudentId());
    }

    @Override
    public int countPending(Long studentId) {
        if (studentId == null) {
            return 0;
        }
        hostingContextHelper.requireParent();
        hostingContextHelper.validateParentStudentAccess(studentId);
        HomeworkPageBo bo = new HomeworkPageBo();
        bo.setStatus(HomeworkStatus.IN_PROGRESS.getCode());
        List<HomeworkTask> tasks = findAssignedHomeworkTasks(studentId, bo);
        if (CollectionUtils.isEmpty(tasks)) {
            return 0;
        }
        List<Long> homeworkIds = tasks.stream()
                .map(HomeworkTask::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(homeworkIds)) {
            return 0;
        }
        // 一次查出该生全部提交，避免逐作业 N+1
        QueryWrapper<HomeworkSubmission> sqw = new QueryWrapper<>();
        sqw.lambda()
                .eq(HomeworkSubmission::getStudentId, studentId)
                .in(HomeworkSubmission::getHomeworkId, homeworkIds)
                .orderByDesc(HomeworkSubmission::getVersion)
                .orderByDesc(HomeworkSubmission::getId);
        Map<Long, Integer> statusByHomework = new HashMap<>();
        for (HomeworkSubmission submission : iHomeworkSubmissionService.list(sqw)) {
            if (submission.getHomeworkId() == null) {
                continue;
            }
            statusByHomework.putIfAbsent(submission.getHomeworkId(), submission.getStatus());
        }
        int count = 0;
        for (Long homeworkId : homeworkIds) {
            Integer status = statusByHomework.get(homeworkId);
            if (status == null || Objects.equals(status, HomeworkStatus.NOT_SUBMITTED.getCode())) {
                count++;
            }
        }
        return count;
    }

    private boolean isAssignedToStudent(HomeworkTask task, Long studentId, List<HomeworkAssignScope> scopes) {
        if (Objects.isNull(task) || Objects.isNull(studentId)) {
            return false;
        }
        return HomeworkAssignScopeHelper.isAssignedToStudent(studentId, task.getClassId(), scopes, this::listClassStudentIds);
    }

    private List<HomeworkAssignScope> loadScopes(Long homeworkId) {
        if (homeworkId == null) {
            return Collections.emptyList();
        }
        QueryWrapper<HomeworkAssignScope> scopeQw = new QueryWrapper<>();
        scopeQw.lambda().eq(HomeworkAssignScope::getHomeworkId, homeworkId);
        return iHomeworkAssignScopeService.list(scopeQw);
    }

    private Map<Long, List<HomeworkAssignScope>> loadScopeMap(List<HomeworkTask> tasks) {
        if (CollectionUtils.isEmpty(tasks)) {
            return Collections.emptyMap();
        }
        List<Long> homeworkIds = tasks.stream()
                .map(HomeworkTask::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(homeworkIds)) {
            return Collections.emptyMap();
        }
        QueryWrapper<HomeworkAssignScope> scopeQw = new QueryWrapper<>();
        scopeQw.lambda().in(HomeworkAssignScope::getHomeworkId, homeworkIds);
        Map<Long, List<HomeworkAssignScope>> scopeMap = new HashMap<>();
        for (HomeworkAssignScope scope : iHomeworkAssignScopeService.list(scopeQw)) {
            scopeMap.computeIfAbsent(scope.getHomeworkId(), key -> new ArrayList<>()).add(scope);
        }
        return scopeMap;
    }

    private List<Long> listClassStudentIds(Long classId) {
        // 家长端判断「是否在作业范围内」按班级在册学员，不再按当日可下发状态过滤，
        // 否则已布置作业会因当天请假/未到而被误判为「作业不存在」。
        if (classId == null) {
            return Collections.emptyList();
        }
        return iStudentClassRelationService.list(new LambdaQueryWrapper<StudentClassRelation>()
                        .eq(StudentClassRelation::getClassId, classId)
                        .eq(StudentClassRelation::getStatus, HostingConstant.STATUS_NORMAL))
                .stream()
                .map(StudentClassRelation::getStudentId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    private LocalDateTime parseDateTime(String text, boolean startOfDay) {
        if (StringUtils.isBlank(text)) {
            return null;
        }
        String value = text.trim();
        if (value.length() == 10) {
            LocalDate date = LocalDate.parse(value);
            return startOfDay ? date.atStartOfDay() : date.atTime(LocalTime.MAX);
        }
        return LocalDateTime.parse(value, DATE_TIME_FORMATTER);
    }

    private Integer getSubmissionStatus(Long homeworkId, Long studentId) {
        QueryWrapper<HomeworkSubmission> sqw = new QueryWrapper<>();
        sqw.lambda()
                .eq(HomeworkSubmission::getHomeworkId, homeworkId)
                .eq(HomeworkSubmission::getStudentId, studentId)
                .orderByDesc(HomeworkSubmission::getVersion)
                .last("limit 1");
        HomeworkSubmission submission = iHomeworkSubmissionService.getOne(sqw);
        return Objects.nonNull(submission) ? submission.getStatus() : HomeworkStatus.NOT_SUBMITTED.getCode();
    }

    private String resolveParentSubmissionStatusText(Integer status) {
        if (Objects.equals(status, HomeworkStatus.REVIEWED.getCode())) {
            return HomeworkStatus.REVIEWED.getDesc();
        }
        if (Objects.equals(status, HomeworkStatus.LATE_SUBMITTED.getCode())) {
            return HomeworkStatus.LATE_SUBMITTED.getDesc();
        }
        if (Objects.equals(status, HomeworkStatus.SUBMITTED.getCode())) {
            return HomeworkStatus.SUBMITTED.getDesc();
        }
        if (Objects.equals(status, HomeworkStatus.NOT_SUBMITTED.getCode())) {
            return HomeworkStatus.NOT_SUBMITTED.getDesc();
        }
        if (status != null && status >= HomeworkStatus.SUBMITTED.getCode()) {
            return HomeworkStatus.SUBMITTED.getDesc();
        }
        return HomeworkStatus.NOT_SUBMITTED.getDesc();
    }

    private HomeworkVo toVo(HomeworkTask task) {
        HomeworkVo vo = new HomeworkVo();
        BeanUtils.copyProperties(task, vo);
        QueryWrapper<TeacherProfile> tqw = new QueryWrapper<>();
        tqw.lambda().eq(TeacherProfile::getUserId, task.getTeacherUserId()).last("limit 1");
        TeacherProfile teacher = iTeacherProfileService.getOne(tqw);
        if (Objects.nonNull(teacher)) {
            vo.setTeacherName(teacher.getName());
        }
        return vo;
    }

    private HomeworkDetailVo buildDetail(HomeworkTask task, Long studentId) {
        HomeworkDetailVo vo = new HomeworkDetailVo();
        BeanUtils.copyProperties(task, vo);
        vo.setSampleAudioUrl(HomeworkAttachmentUtil.resolveSampleAudioUrl(task.getAttachmentUrls()));
        QueryWrapper<TeacherProfile> tqw = new QueryWrapper<>();
        tqw.lambda().eq(TeacherProfile::getUserId, task.getTeacherUserId()).last("limit 1");
        TeacherProfile teacher = iTeacherProfileService.getOne(tqw);
        if (Objects.nonNull(teacher)) {
            vo.setTeacherName(teacher.getName());
        }
        if (Objects.nonNull(studentId)) {
            StudentProfile student = iStudentProfileService.getById(studentId);
            if (Objects.nonNull(student)) {
                vo.setStudentId(student.getId());
                vo.setStudentName(student.getName());
            }
            QueryWrapper<HomeworkSubmission> sqw = new QueryWrapper<>();
            sqw.lambda()
                    .eq(HomeworkSubmission::getHomeworkId, task.getId())
                    .eq(HomeworkSubmission::getStudentId, studentId)
                    .orderByDesc(HomeworkSubmission::getVersion)
                    .last("limit 1");
            HomeworkSubmission submission = iHomeworkSubmissionService.getOne(sqw);
            if (Objects.nonNull(submission)) {
                vo.setSubmitContent(submission.getContent());
                vo.setSubmitTime(submission.getSubmitTime());
                vo.setSubmitStatus(submission.getStatus());
                vo.setSubmitStatusText(resolveParentSubmissionStatusText(submission.getStatus()));
                vo.setSubmissionId(submission.getId());
                QueryWrapper<HomeworkSubmissionFile> fqw = new QueryWrapper<>();
                fqw.lambda().eq(HomeworkSubmissionFile::getSubmissionId, submission.getId());
                List<HomeworkFileVo> files = iHomeworkSubmissionFileService.list(fqw).stream().map(f -> {
                    HomeworkFileVo fv = new HomeworkFileVo();
                    fv.setFileType(f.getFileType());
                    fv.setFileUrl(f.getFileUrl());
                    return fv;
                }).collect(Collectors.toList());
                vo.setSubmitFiles(files);
                QueryWrapper<HomeworkReview> rqw = new QueryWrapper<>();
                rqw.lambda().eq(HomeworkReview::getSubmissionId, submission.getId()).last("limit 1");
                HomeworkReview review = iHomeworkReviewService.getOne(rqw);
                if (Objects.nonNull(review)) {
                    vo.setStarScore(review.getStarScore());
                    vo.setReviewComment(review.getComment());
                    vo.setWrongImageUrls(review.getWrongImageUrls());
                    vo.setVoiceUrl(review.getVoiceUrl());
                }
            }
        }
        return vo;
    }
}
