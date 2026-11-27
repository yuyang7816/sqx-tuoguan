package com.sqx.app.hosting.homework.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.bo.*;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.domain.vo.HomeworkDetailVo;
import com.sqx.app.hosting.domain.vo.HomeworkFileVo;
import com.sqx.app.hosting.domain.vo.HomeworkMetaVo;
import com.sqx.app.hosting.domain.vo.HomeworkSubmissionVo;
import com.sqx.app.hosting.domain.vo.HomeworkVo;
import com.sqx.app.hosting.enums.HomeworkStatus;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.app.hosting.enums.MessageType;
import com.sqx.app.hosting.message.service.HostingNotificationService;
import com.sqx.app.hosting.homework.service.TeacherHomeworkService;
import com.sqx.app.hosting.utils.HostingAvatarHelper;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.app.hosting.utils.HomeworkAssignScopeHelper;
import com.sqx.app.hosting.utils.HomeworkAttachmentUtil;
import com.sqx.app.hosting.utils.HomeworkEligibleStudentHelper;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.mybatis.utils.PageUtil;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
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
 * Teacher Homework Service 服务实现。
 */
@Service
public class TeacherHomeworkServiceImpl implements TeacherHomeworkService {

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private IHomeworkTaskService iHomeworkTaskService;
    @Resource
    private IHomeworkAssignScopeService iHomeworkAssignScopeService;
    @Resource
    private IHomeworkSubmissionService iHomeworkSubmissionService;
    @Resource
    private IHomeworkReviewService iHomeworkReviewService;
    @Resource
    private IHomeworkSubmissionFileService iHomeworkSubmissionFileService;
    @Resource
    private IStudentProfileService iStudentProfileService;
    @Resource
    private ITeacherProfileService iTeacherProfileService;
    @Resource
    private HostingNotificationService hostingNotificationService;
    @Resource
    private IStudentParentRelationService iStudentParentRelationService;
    @Resource
    private HomeworkEligibleStudentHelper homeworkEligibleStudentHelper;

        /**
     * create
     */
public void create(HomeworkCreateBo bo) {
        hostingContextHelper.requireTeacher();
        hostingContextHelper.validateTeacherClassAccess(bo.getClassId());
        validateHomeworkPayload(bo);
        Long teacherId = hostingContextHelper.getCurrentUserId();
        boolean saveDraft = Boolean.TRUE.equals(bo.getSaveDraft());

        HomeworkTask task = new HomeworkTask();
        task.setTeacherUserId(teacherId);
        task.setClassId(bo.getClassId());
        task.setSubject(bo.getSubject());
        task.setTitle(bo.getTitle());
        task.setDescription(bo.getDescription());
        task.setAttachmentUrls(bo.getAttachmentUrls());
        task.setDeadline(resolveDeadline(bo.getDeadline(), saveDraft));
        task.setStatus(saveDraft ? HomeworkStatus.DRAFT.getCode() : HomeworkStatus.IN_PROGRESS.getCode());
        task.setAllowLateSubmit(Objects.nonNull(bo.getAllowLateSubmit()) ? bo.getAllowLateSubmit() : 0);
        iHomeworkTaskService.save(task);
        saveAssignScope(task.getId(), bo.getClassId(), bo.getStudentIds());
        if (!saveDraft) {
            notifyParentsHomework(task);
        }
    }

    private void notifyParentsHomework(HomeworkTask task) {
        List<Long> targetStudentIds = resolveAssignedStudentIds(task);
        if (CollectionUtils.isEmpty(targetStudentIds)) {
            return;
        }
        String jumpUrl = "/pages/homework/detail?homeworkId=" + task.getId();
        for (Long studentId : targetStudentIds) {
            QueryWrapper<StudentParentRelation> qw = new QueryWrapper<>();
            qw.lambda().eq(StudentParentRelation::getStudentId, studentId);
            Set<Long> notifiedParentIds = new HashSet<>();
            for (StudentParentRelation relation : iStudentParentRelationService.list(qw)) {
                if (!notifiedParentIds.add(relation.getParentUserId())) {
                    continue;
                }
                hostingNotificationService.send(relation.getParentUserId(), studentId,
                        HostingRoleType.PARENT.getCode(), MessageType.HOMEWORK.getCode(),
                        "新作业通知", task.getTitle(), "homework", task.getId(), jumpUrl + "&studentId=" + studentId);
            }
        }
    }

    @Override
    public void update(HomeworkUpdateBo bo) {
        hostingContextHelper.requireTeacher();
        hostingContextHelper.validateTeacherClassAccess(bo.getClassId());
        validateHomeworkPayload(bo);
        HomeworkTask task = requireOwnedHomework(bo.getHomeworkId());
        hostingContextHelper.validateTeacherClassAccess(task.getClassId());
        boolean saveDraft = Boolean.TRUE.equals(bo.getSaveDraft());
        Integer previousStatus = task.getStatus();

        task.setClassId(bo.getClassId());
        task.setSubject(bo.getSubject());
        task.setTitle(bo.getTitle());
        task.setDescription(bo.getDescription());
        task.setAttachmentUrls(bo.getAttachmentUrls());
        task.setDeadline(resolveDeadline(bo.getDeadline(), saveDraft));
        task.setAllowLateSubmit(Objects.nonNull(bo.getAllowLateSubmit()) ? bo.getAllowLateSubmit() : 0);
        if (saveDraft) {
            task.setStatus(HomeworkStatus.DRAFT.getCode());
        } else if (Objects.equals(previousStatus, HomeworkStatus.DRAFT.getCode())) {
            task.setStatus(HomeworkStatus.IN_PROGRESS.getCode());
        } else if (Objects.equals(task.getStatus(), HomeworkStatus.ENDED.getCode())
                && task.getDeadline() != null
                && task.getDeadline().isAfter(LocalDateTime.now())) {
            task.setStatus(HomeworkStatus.IN_PROGRESS.getCode());
        }
        iHomeworkTaskService.updateById(task);
        replaceAssignScope(task.getId(), bo.getClassId(), bo.getStudentIds());
        if (!saveDraft && Objects.equals(previousStatus, HomeworkStatus.DRAFT.getCode())) {
            notifyParentsHomework(task);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publish(Long homeworkId) {
        hostingContextHelper.requireTeacher();
        HomeworkTask task = requireOwnedHomework(homeworkId);
        hostingContextHelper.validateTeacherClassAccess(task.getClassId());
        if (!Objects.equals(task.getStatus(), HomeworkStatus.DRAFT.getCode())) {
            throw new BizException("仅草稿作业可发布");
        }
        if (task.getDeadline() == null) {
            throw new BizException("请先设置截止时间后再发布");
        }
        if (!task.getDeadline().isAfter(LocalDateTime.now())) {
            throw new BizException("截止时间需晚于当前时间");
        }
        task.setStatus(HomeworkStatus.IN_PROGRESS.getCode());
        iHomeworkTaskService.updateById(task);
        notifyParentsHomework(task);
    }

    @Override
    public void delete(Long homeworkId) {
        hostingContextHelper.requireTeacher();
        HomeworkTask task = iHomeworkTaskService.getById(homeworkId);
        if (task == null) {
            throw new BizException(HostingError.HOMEWORK_NOT_FOUND);
        }
        if (!Objects.equals(task.getTeacherUserId(), hostingContextHelper.getCurrentUserId())) {
            throw new BizException(HostingError.ACCESS_DENIED);
        }
        hostingContextHelper.validateTeacherClassAccess(task.getClassId());
        iHomeworkTaskService.removeById(homeworkId);
        QueryWrapper<HomeworkAssignScope> scopeQw = new QueryWrapper<>();
        scopeQw.lambda().eq(HomeworkAssignScope::getHomeworkId, homeworkId);
        iHomeworkAssignScopeService.remove(scopeQw);
    }

        /**
     * list
     */
public IPage<HomeworkVo> list(HomeworkPageBo bo) {
        hostingContextHelper.requireTeacher();
        Long classId = hostingContextHelper.resolveTeacherClassId(bo.getClassId());
        expireOverdueHomework(classId);

        Page<HomeworkTask> page = PageUtil.initPage(bo.getPage(), bo.getLimit());
        QueryWrapper<HomeworkTask> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(HomeworkTask::getClassId, classId)
                .eq(Objects.nonNull(bo.getStatus()), HomeworkTask::getStatus, bo.getStatus())
                .orderByDesc(HomeworkTask::getCreateTime);
        IPage<HomeworkTask> iPage = iHomeworkTaskService.page(page, qw);
        List<HomeworkVo> voList = iPage.getRecords().stream().map(this::toVo).collect(Collectors.toList());
        return PageUtil.copyPage(iPage, voList);
    }

        /**
     * review
     */
public void review(HomeworkReviewBo bo) {
        hostingContextHelper.requireTeacher();
        Long teacherId = hostingContextHelper.getCurrentUserId();

        HomeworkSubmission submission = iHomeworkSubmissionService.getById(bo.getSubmissionId());
        if (Objects.isNull(submission)) {
            throw new BizException(HostingError.SUBMISSION_NOT_FOUND);
        }

        HomeworkTask task = iHomeworkTaskService.getById(submission.getHomeworkId());
        if (Objects.isNull(task)) {
            throw new BizException(HostingError.HOMEWORK_NOT_FOUND);
        }
        hostingContextHelper.validateTeacherClassAccess(task.getClassId());

        QueryWrapper<HomeworkReview> existQw = new QueryWrapper<>();
        existQw.lambda().eq(HomeworkReview::getSubmissionId, submission.getId()).last("limit 1");
        HomeworkReview review = iHomeworkReviewService.getOne(existQw);
        if (Objects.isNull(review)) {
            review = new HomeworkReview();
            review.setSubmissionId(submission.getId());
        }
        review.setTeacherUserId(teacherId);
        review.setStarScore(bo.getStarScore());
        review.setComment(bo.getComment());
        review.setWrongImageUrls(bo.getWrongImageUrls());
        review.setVoiceUrl(bo.getVoiceUrl());
        iHomeworkReviewService.saveOrUpdate(review);

        submission.setStatus(HomeworkStatus.REVIEWED.getCode());
        iHomeworkSubmissionService.updateById(submission);
        hostingNotificationService.send(submission.getParentUserId(), submission.getStudentId(),
                HostingRoleType.PARENT.getCode(), MessageType.HOMEWORK.getCode(),
                "作业已批改", task.getTitle(), "homework", task.getId(),
                "/pages/homework/detail?homeworkId=" + task.getId() + "&studentId=" + submission.getStudentId());
    }

        /**
     * detail
     */
public HomeworkDetailVo detail(HomeworkInfoBo bo) {
        hostingContextHelper.requireTeacher();
        HomeworkTask task = iHomeworkTaskService.getById(bo.getHomeworkId());
        if (Objects.isNull(task)) {
            throw new BizException(HostingError.HOMEWORK_NOT_FOUND);
        }
        hostingContextHelper.validateTeacherClassAccess(task.getClassId());
        if (bo.getStudentId() == null) {
            throw new BizException("请先选择学生");
        }
        return buildDetail(task, bo.getStudentId());
    }

    @Override
    public IPage<HomeworkSubmissionVo> listSubmissions(HomeworkSubmissionListBo bo) {
        hostingContextHelper.requireTeacher();
        HomeworkTask task = iHomeworkTaskService.getById(bo.getHomeworkId());
        if (Objects.isNull(task)) {
            throw new BizException(HostingError.HOMEWORK_NOT_FOUND);
        }
        hostingContextHelper.validateTeacherClassAccess(task.getClassId());

        List<HomeworkSubmission> submissions = iHomeworkSubmissionService.list(new LambdaQueryWrapper<HomeworkSubmission>()
                .eq(HomeworkSubmission::getHomeworkId, bo.getHomeworkId())
                .orderByDesc(HomeworkSubmission::getVersion)
                .orderByDesc(HomeworkSubmission::getSubmitTime));
        Map<Long, HomeworkSubmission> latestByStudent = new LinkedHashMap<>();
        for (HomeworkSubmission submission : submissions) {
            if (submission.getStudentId() == null) {
                continue;
            }
            latestByStudent.putIfAbsent(submission.getStudentId(), submission);
        }

        List<HomeworkSubmission> filtered = latestByStudent.values().stream()
                .filter(submission -> matchReviewStatus(submission, bo.getReviewStatus()))
                .sorted(Comparator
                        .comparing((HomeworkSubmission item) -> isPendingReview(item.getStatus()) ? 0 : 1)
                        .thenComparing(HomeworkSubmission::getSubmitTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());

        long pageNo = bo.getPage() == null || bo.getPage() < 1 ? 1L : bo.getPage();
        long pageSize = bo.getLimit() == null || bo.getLimit() < 1 ? 20L : bo.getLimit();
        int fromIndex = (int) Math.min((pageNo - 1) * pageSize, filtered.size());
        int toIndex = (int) Math.min(fromIndex + pageSize, filtered.size());
        List<HomeworkSubmission> pageRecords = filtered.subList(fromIndex, toIndex);

        Map<Long, StudentProfile> studentMap = loadStudentMap(pageRecords.stream()
                .map(HomeworkSubmission::getStudentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));
        Map<Long, String> previewMap = loadPreviewImageMap(pageRecords.stream()
                .map(HomeworkSubmission::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));
        Map<Long, HomeworkReview> reviewMap = loadReviewMap(pageRecords.stream()
                .map(HomeworkSubmission::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));

        List<HomeworkSubmissionVo> voList = pageRecords.stream()
                .map(submission -> toSubmissionVo(submission,
                        studentMap.get(submission.getStudentId()),
                        previewMap.get(submission.getId()),
                        reviewMap.get(submission.getId())))
                .collect(Collectors.toList());

        Page<HomeworkSubmissionVo> page = new Page<>(pageNo, pageSize, filtered.size());
        page.setRecords(voList);
        return page;
    }

    private HomeworkVo toVo(HomeworkTask task) {
        HomeworkVo vo = new HomeworkVo();
        BeanUtils.copyProperties(task, vo);
        vo.setStatusText(resolveStatusText(task.getStatus()));
        QueryWrapper<TeacherProfile> tqw = new QueryWrapper<>();
        tqw.lambda().eq(TeacherProfile::getUserId, task.getTeacherUserId()).last("limit 1");
        TeacherProfile teacher = iTeacherProfileService.getOne(tqw);
        if (Objects.nonNull(teacher)) {
            vo.setTeacherName(teacher.getName());
        }
        fillStatistics(vo, task);
        return vo;
    }

    private void fillStatistics(HomeworkVo vo, HomeworkTask task) {
        int totalCount = resolveTargetStudentCount(task);
        Set<Long> submittedStudentIds = listSubmittedStudentIds(task.getId());
        int submitCount = submittedStudentIds.size();
        int pendingReviewCount = countPendingReview(task.getId());
        vo.setTotalCount(totalCount);
        vo.setSubmitCount(submitCount);
        vo.setUnsubmittedCount(Math.max(totalCount - submitCount, 0));
        vo.setPendingReviewCount(pendingReviewCount);
    }

    private int resolveTargetStudentCount(HomeworkTask task) {
        List<Long> studentIds = resolveAssignedStudentIds(task);
        return studentIds.size();
    }

    private List<Long> resolveAssignedStudentIds(HomeworkTask task) {
        return HomeworkAssignScopeHelper.resolveAssignedStudentIds(task.getClassId(), loadScopes(task.getId()), this::listClassStudentIds);
    }

    private List<HomeworkAssignScope> loadScopes(Long homeworkId) {
        if (homeworkId == null) {
            return new ArrayList<>();
        }
        QueryWrapper<HomeworkAssignScope> scopeQw = new QueryWrapper<>();
        scopeQw.lambda().eq(HomeworkAssignScope::getHomeworkId, homeworkId);
        return iHomeworkAssignScopeService.list(scopeQw);
    }

    @Override
    public HomeworkMetaVo meta(Long homeworkId) {
        hostingContextHelper.requireTeacher();
        HomeworkTask task = requireOwnedHomework(homeworkId);
        hostingContextHelper.validateTeacherClassAccess(task.getClassId());
        HomeworkMetaVo vo = new HomeworkMetaVo();
        BeanUtils.copyProperties(task, vo);
        List<Long> assignedStudentIds = resolveAssignedStudentIds(task);
        List<Long> classStudentIds = listClassStudentIds(task.getClassId());
        if (assignedStudentIds.size() < classStudentIds.size()) {
            vo.setStudentIds(assignedStudentIds);
        } else {
            vo.setStudentIds(new ArrayList<>());
        }
        return vo;
    }

    private List<Long> listClassStudentIds(Long classId) {
        return homeworkEligibleStudentHelper.listEligibleClassStudentIds(classId);
    }

    private Set<Long> listSubmittedStudentIds(Long homeworkId) {
        return iHomeworkSubmissionService.list(new LambdaQueryWrapper<HomeworkSubmission>()
                        .eq(HomeworkSubmission::getHomeworkId, homeworkId))
                .stream()
                .map(HomeworkSubmission::getStudentId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));
    }

    private int countPendingReview(Long homeworkId) {
        return (int) iHomeworkSubmissionService.count(new LambdaQueryWrapper<HomeworkSubmission>()
                .eq(HomeworkSubmission::getHomeworkId, homeworkId)
                .in(HomeworkSubmission::getStatus,
                        HomeworkStatus.SUBMITTED.getCode(),
                        HomeworkStatus.LATE_SUBMITTED.getCode()));
    }

    private void expireOverdueHomework(Long classId) {
        LocalDateTime now = LocalDateTime.now();
        List<HomeworkTask> overdueTasks = iHomeworkTaskService.list(new LambdaQueryWrapper<HomeworkTask>()
                .eq(classId != null, HomeworkTask::getClassId, classId)
                .eq(HomeworkTask::getStatus, HomeworkStatus.IN_PROGRESS.getCode())
                .isNotNull(HomeworkTask::getDeadline)
                .lt(HomeworkTask::getDeadline, now));
        if (CollectionUtils.isEmpty(overdueTasks)) {
            return;
        }
        for (HomeworkTask task : overdueTasks) {
            task.setStatus(HomeworkStatus.ENDED.getCode());
        }
        iHomeworkTaskService.updateBatchById(overdueTasks);
    }

    private void validateHomeworkPayload(HomeworkCreateBo bo) {
        if (Boolean.TRUE.equals(bo.getSaveDraft())) {
            return;
        }
        // 截止时间允许为空：由 resolveDeadline 兜底默认 +7 天，避免直接发布落库失败
        if (bo.getDeadline() != null && !bo.getDeadline().isAfter(LocalDateTime.now())) {
            throw new BizException("截止时间需晚于当前时间");
        }
    }

    private LocalDateTime resolveDeadline(LocalDateTime deadline, boolean saveDraft) {
        if (deadline != null) {
            return deadline;
        }
        // 草稿与直接发布均兜底默认截止，避免 homework_task.deadline 非空约束落库失败
        return LocalDateTime.now().plusDays(7).withHour(23).withMinute(59).withSecond(0).withNano(0);
    }

    private void saveAssignScope(Long homeworkId, Long classId, List<Long> studentIds) {
        List<Long> targetStudentIds = resolveTargetStudentIds(classId, studentIds);
        if (CollectionUtils.isEmpty(targetStudentIds)) {
            HomeworkAssignScope scope = new HomeworkAssignScope();
            scope.setHomeworkId(homeworkId);
            scope.setScopeType(1);
            scope.setScopeId(classId);
            iHomeworkAssignScopeService.save(scope);
            return;
        }
        for (Long studentId : targetStudentIds) {
            HomeworkAssignScope scope = new HomeworkAssignScope();
            scope.setHomeworkId(homeworkId);
            scope.setScopeType(2);
            scope.setScopeId(studentId);
            iHomeworkAssignScopeService.save(scope);
        }
    }

    private List<Long> resolveTargetStudentIds(Long classId, List<Long> studentIds) {
        if (CollectionUtils.isNotEmpty(studentIds)) {
            return homeworkEligibleStudentHelper.filterEligibleStudentIds(studentIds, LocalDateTime.now().toLocalDate());
        }
        return homeworkEligibleStudentHelper.listEligibleClassStudentIds(classId);
    }

    private void replaceAssignScope(Long homeworkId, Long classId, List<Long> studentIds) {
        QueryWrapper<HomeworkAssignScope> scopeQw = new QueryWrapper<>();
        scopeQw.lambda().eq(HomeworkAssignScope::getHomeworkId, homeworkId);
        iHomeworkAssignScopeService.remove(scopeQw);
        saveAssignScope(homeworkId, classId, studentIds);
    }

    private HomeworkTask requireOwnedHomework(Long homeworkId) {
        HomeworkTask task = iHomeworkTaskService.getById(homeworkId);
        if (task == null) {
            throw new BizException(HostingError.HOMEWORK_NOT_FOUND);
        }
        if (!Objects.equals(task.getTeacherUserId(), hostingContextHelper.getCurrentUserId())) {
            throw new BizException(HostingError.ACCESS_DENIED);
        }
        return task;
    }

    private String resolveStatusText(Integer status) {
        if (Objects.equals(status, HomeworkStatus.DRAFT.getCode())) {
            return HomeworkStatus.DRAFT.getDesc();
        }
        if (Objects.equals(status, HomeworkStatus.IN_PROGRESS.getCode())) {
            return HomeworkStatus.IN_PROGRESS.getDesc();
        }
        if (Objects.equals(status, HomeworkStatus.ENDED.getCode())) {
            return HomeworkStatus.ENDED.getDesc();
        }
        return HomeworkStatus.IN_PROGRESS.getDesc();
    }

    private HomeworkDetailVo buildDetail(HomeworkTask task, Long studentId) {
        HomeworkDetailVo vo = new HomeworkDetailVo();
        BeanUtils.copyProperties(task, vo);
        vo.setSampleAudioUrl(HomeworkAttachmentUtil.resolveSampleAudioUrl(task.getAttachmentUrls()));
        if (Objects.isNull(studentId)) {
            return vo;
        }
        StudentProfile student = iStudentProfileService.getById(studentId);
        if (Objects.nonNull(student)) {
            vo.setStudentId(student.getId());
            vo.setStudentName(student.getName());
            vo.setStudentAvatar(HostingAvatarHelper.resolve(student.getAvatar()));
        }
        HomeworkSubmission submission = loadLatestSubmission(task.getId(), studentId);
        if (Objects.isNull(submission)) {
            // 未提交：仍返回作业基础信息 + 学员信息，便于教师端查看待交进度
            vo.setSubmitStatus(0);
            vo.setSubmitStatusText("未提交");
            return vo;
        }
        fillSubmissionDetail(vo, submission);
        return vo;
    }

    private HomeworkSubmission loadLatestSubmission(Long homeworkId, Long studentId) {
        QueryWrapper<HomeworkSubmission> sqw = new QueryWrapper<>();
        sqw.lambda()
                .eq(HomeworkSubmission::getHomeworkId, homeworkId)
                .eq(HomeworkSubmission::getStudentId, studentId)
                .orderByDesc(HomeworkSubmission::getVersion)
                .last("limit 1");
        return iHomeworkSubmissionService.getOne(sqw);
    }

    private void fillSubmissionDetail(HomeworkDetailVo vo, HomeworkSubmission submission) {
        vo.setSubmissionId(submission.getId());
        vo.setSubmitContent(submission.getContent());
        vo.setSubmitTime(submission.getSubmitTime());
        vo.setSubmitStatus(submission.getStatus());
        vo.setSubmitStatusText(resolveSubmissionStatusText(submission));
        vo.setVersion(submission.getVersion());
        QueryWrapper<HomeworkSubmissionFile> fqw = new QueryWrapper<>();
        fqw.lambda().eq(HomeworkSubmissionFile::getSubmissionId, submission.getId());
        List<HomeworkFileVo> files = iHomeworkSubmissionFileService.list(fqw).stream().map(file -> {
            HomeworkFileVo fileVo = new HomeworkFileVo();
            fileVo.setFileType(file.getFileType());
            fileVo.setFileUrl(file.getFileUrl());
            return fileVo;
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

    private HomeworkSubmissionVo toSubmissionVo(HomeworkSubmission submission,
                                                StudentProfile student,
                                                String previewImageUrl,
                                                HomeworkReview review) {
        HomeworkSubmissionVo vo = new HomeworkSubmissionVo();
        vo.setSubmissionId(submission.getId());
        vo.setHomeworkId(submission.getHomeworkId());
        vo.setStudentId(submission.getStudentId());
        vo.setSubmitTime(submission.getSubmitTime());
        vo.setSubmitStatus(submission.getStatus());
        vo.setSubmitStatusText(resolveSubmissionStatusText(submission));
        vo.setVersion(submission.getVersion());
        vo.setPreviewImageUrl(previewImageUrl);
        if (student != null) {
            vo.setStudentName(student.getName());
            vo.setStudentAvatar(HostingAvatarHelper.resolve(student.getAvatar()));
        }
        if (review != null) {
            vo.setStarScore(review.getStarScore());
        }
        return vo;
    }

    private Map<Long, StudentProfile> loadStudentMap(Set<Long> studentIds) {
        if (CollectionUtils.isEmpty(studentIds)) {
            return new HashMap<>();
        }
        return iStudentProfileService.listByIds(studentIds).stream()
                .collect(Collectors.toMap(StudentProfile::getId, item -> item, (left, right) -> left));
    }

    private Map<Long, String> loadPreviewImageMap(Set<Long> submissionIds) {
        if (CollectionUtils.isEmpty(submissionIds)) {
            return new HashMap<>();
        }
        QueryWrapper<HomeworkSubmissionFile> fqw = new QueryWrapper<>();
        fqw.lambda()
                .in(HomeworkSubmissionFile::getSubmissionId, submissionIds)
                .eq(HomeworkSubmissionFile::getFileType, 1);
        Map<Long, String> previewMap = new HashMap<>();
        for (HomeworkSubmissionFile file : iHomeworkSubmissionFileService.list(fqw)) {
            previewMap.putIfAbsent(file.getSubmissionId(), file.getFileUrl());
        }
        return previewMap;
    }

    private Map<Long, HomeworkReview> loadReviewMap(Set<Long> submissionIds) {
        if (CollectionUtils.isEmpty(submissionIds)) {
            return new HashMap<>();
        }
        QueryWrapper<HomeworkReview> rqw = new QueryWrapper<>();
        rqw.lambda().in(HomeworkReview::getSubmissionId, submissionIds);
        return iHomeworkReviewService.list(rqw).stream()
                .collect(Collectors.toMap(HomeworkReview::getSubmissionId, item -> item, (left, right) -> left));
    }

    private boolean matchReviewStatus(HomeworkSubmission submission, Integer reviewStatus) {
        if (reviewStatus == null) {
            return true;
        }
        if (Objects.equals(reviewStatus, 1)) {
            return isPendingReview(submission.getStatus());
        }
        if (Objects.equals(reviewStatus, 2)) {
            return Objects.equals(submission.getStatus(), HomeworkStatus.REVIEWED.getCode());
        }
        return true;
    }

    private boolean isPendingReview(Integer status) {
        return Objects.equals(status, HomeworkStatus.SUBMITTED.getCode())
                || Objects.equals(status, HomeworkStatus.LATE_SUBMITTED.getCode());
    }

    private String resolveSubmissionStatusText(HomeworkSubmission submission) {
        Integer status = submission.getStatus();
        String versionSuffix = buildVersionSuffix(submission.getVersion());
        if (Objects.equals(status, HomeworkStatus.REVIEWED.getCode())) {
            return HomeworkStatus.REVIEWED.getDesc() + versionSuffix;
        }
        if (Objects.equals(status, HomeworkStatus.LATE_SUBMITTED.getCode())) {
            return "补交待批改" + versionSuffix;
        }
        if (Objects.equals(status, HomeworkStatus.SUBMITTED.getCode())) {
            return "待批改" + versionSuffix;
        }
        HomeworkStatus matched = null;
        for (HomeworkStatus item : HomeworkStatus.values()) {
            if (Objects.equals(item.getCode(), status)) {
                matched = item;
                break;
            }
        }
        return (matched == null ? "已提交" : matched.getDesc()) + versionSuffix;
    }

    private String buildVersionSuffix(Integer version) {
        if (version == null || version <= 1) {
            return "";
        }
        return " · 第" + version + "次提交";
    }
}
