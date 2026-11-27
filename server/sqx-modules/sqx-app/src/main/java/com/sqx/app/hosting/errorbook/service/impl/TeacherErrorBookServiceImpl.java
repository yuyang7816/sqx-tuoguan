package com.sqx.app.hosting.errorbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sqx.app.hosting.db.service.IOrgClassService;
import com.sqx.app.hosting.db.service.IStudentParentRelationService;
import com.sqx.app.hosting.db.service.IStudentProfileService;
import com.sqx.app.hosting.db.service.IWrongQuestionService;
import com.sqx.app.hosting.db.service.IWrongQuestionStudentService;
import com.sqx.app.hosting.domain.bo.*;
import com.sqx.app.hosting.domain.entity.OrgClass;
import com.sqx.app.hosting.domain.entity.ParentProfile;
import com.sqx.app.hosting.domain.entity.StudentParentRelation;
import com.sqx.app.hosting.domain.entity.StudentProfile;
import com.sqx.app.hosting.domain.entity.WrongQuestion;
import com.sqx.app.hosting.domain.entity.WrongQuestionStudent;
import com.sqx.app.hosting.domain.vo.*;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.app.hosting.enums.MessageType;
import com.sqx.app.hosting.enums.WrongQuestionCorrectStatus;
import com.sqx.app.hosting.enums.WrongQuestionStatus;
import com.sqx.app.hosting.errorbook.doubao.DoubaoImageClient;
import com.sqx.app.hosting.errorbook.service.TeacherErrorBookService;
import com.sqx.app.hosting.message.service.HostingNotificationService;
import com.sqx.app.hosting.utils.HostingAvatarHelper;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.app.hosting.utils.WrongQuestionFieldHelper;
import lombok.extern.slf4j.Slf4j;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.mybatis.utils.PageUtil;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class TeacherErrorBookServiceImpl implements TeacherErrorBookService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int TOP_STAT_LIMIT = 5;

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private IWrongQuestionService iWrongQuestionService;
    @Resource
    private IWrongQuestionStudentService iWrongQuestionStudentService;
    @Resource
    private IStudentProfileService iStudentProfileService;
    @Resource
    private IOrgClassService iOrgClassService;
    @Resource
    private IStudentParentRelationService iStudentParentRelationService;
    @Resource
    private HostingNotificationService hostingNotificationService;
    @Resource
    private DoubaoImageClient doubaoImageClient;
    @Resource
    private com.sqx.app.hosting.db.service.IParentProfileService iParentProfileService;


    private static final int AI_SAME_QUESTION_MAX = 5;
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(WrongQuestionSaveBo bo) {
        hostingContextHelper.requireTeacher();
        Long teacherId = hostingContextHelper.getCurrentUserId();

        WrongQuestion question = new WrongQuestion();
        BeanUtils.copyProperties(bo, question);
        question.setTeacherUserId(teacherId);
        question.setStatus(WrongQuestionStatus.NORMAL);
        question.setOcrSource(StringUtils.defaultIfBlank(bo.getOcrSource(), "manual"));
        Map<String, String> fieldValues = WrongQuestionFieldHelper.mergeLegacyFields(
                bo.getFieldValues(),
                bo.getSubject(),
                bo.getGrade(),
                bo.getQuestionType(),
                bo.getKnowledgePoint(),
                bo.getWrongReason(),
                bo.getSource()
        );
        WrongQuestionFieldHelper.applyFieldValues(question, fieldValues);
        if (StringUtils.isBlank(question.getSubject())) {
            question.setSubject(StringUtils.defaultIfBlank(fieldValues.get("subject"), "未分类"));
        }
        iWrongQuestionService.save(question);
        saveStudentRelations(question.getId(), bo.getStudentIds());
        notifyParentsNewWrongQuestion(question, bo.getStudentIds());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(WrongQuestionUpdateBo bo) {
        hostingContextHelper.requireTeacher();
        WrongQuestion question = requireOwnedQuestion(bo.getId());
        question.setTitle(bo.getTitle());
        question.setCorrectAnswer(bo.getCorrectAnswer());
        question.setAnalysis(bo.getAnalysis());
        question.setImageUrls(bo.getImageUrls());
        Map<String, String> fieldValues = WrongQuestionFieldHelper.mergeLegacyFields(
                bo.getFieldValues(),
                bo.getSubject(),
                bo.getGrade(),
                bo.getQuestionType(),
                bo.getKnowledgePoint(),
                bo.getWrongReason(),
                bo.getSource()
        );
        WrongQuestionFieldHelper.applyFieldValues(question, fieldValues);
        if (StringUtils.isBlank(question.getSubject())) {
            question.setSubject(StringUtils.defaultIfBlank(fieldValues.get("subject"), "未分类"));
        }
        if (StringUtils.isNotBlank(bo.getOcrSource())) {
            question.setOcrSource(bo.getOcrSource());
        }
        iWrongQuestionService.updateById(question);
        if (bo.getStudentIds() != null) {
            removeStudentRelations(question.getId());
            saveStudentRelations(question.getId(), bo.getStudentIds());
            notifyParentsNewWrongQuestion(question, bo.getStudentIds());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(WrongQuestionIdBo bo) {
        hostingContextHelper.requireTeacher();
        requireOwnedQuestion(bo.getId());
        removeStudentRelations(bo.getId());
        iWrongQuestionService.removeById(bo.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void archive(WrongQuestionArchiveBo bo) {
        hostingContextHelper.requireTeacher();
        if (!Objects.equals(bo.getStatus(), WrongQuestionStatus.NORMAL)
                && !Objects.equals(bo.getStatus(), WrongQuestionStatus.ARCHIVED)) {
            throw new BizException("状态值无效");
        }
        WrongQuestion question = requireOwnedQuestion(bo.getId());
        question.setStatus(bo.getStatus());
        iWrongQuestionService.updateById(question);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WrongQuestionRetryVo retry(WrongQuestionRetryBo bo) {
        hostingContextHelper.requireTeacher();
        WrongQuestion question = requireOwnedQuestion(bo.getWrongQuestionId());
        requireTeacherStudent(bo.getStudentId());

        QueryWrapper<WrongQuestionStudent> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(WrongQuestionStudent::getWrongQuestionId, bo.getWrongQuestionId())
                .eq(WrongQuestionStudent::getStudentId, bo.getStudentId())
                .last("limit 1");
        WrongQuestionStudent rel = iWrongQuestionStudentService.getOne(qw);
        if (rel == null) {
            throw new BizException("该学生未关联此错题");
        }
        int retryCount = (rel.getRetryCount() == null ? 0 : rel.getRetryCount()) + 1;
        LocalDateTime now = LocalDateTime.now();
        rel.setRetryCount(retryCount);
        rel.setLastRetryTime(now);
        rel.setCorrectStatus(WrongQuestionCorrectStatus.PENDING.getCode());
        rel.setCorrectImageUrls(null);
        rel.setSubmitTime(null);
        rel.setReviewComment(null);
        rel.setReviewTime(null);
        rel.setReviewedBy(null);
        iWrongQuestionStudentService.updateById(rel);

        String jumpUrl = "/packageCenter/pages/errorbook/detail?id=" + question.getId()
                + "&studentId=" + bo.getStudentId();
        notifyParents(bo.getStudentId(), "错题需重新订正",
                StringUtils.defaultIfBlank(question.getTitle(), "老师安排了单独重练，请重新拍照提交"),
                "errorbook_retry", System.currentTimeMillis(), jumpUrl);

        WrongQuestionRetryVo vo = new WrongQuestionRetryVo();
        vo.setRetryCount(retryCount);
        vo.setLastRetryTime(now);
        return vo;
    }

    @Override
    public IPage<WrongQuestionVo> list(WrongQuestionPageBo bo) {
        hostingContextHelper.requireTeacher();
        Long teacherId = hostingContextHelper.getCurrentUserId();
        if (bo.getStudentId() != null) {
            requireTeacherStudent(bo.getStudentId());
        }
        Page<WrongQuestion> page = PageUtil.initPage(bo.getPage(), bo.getLimit());

        QueryWrapper<WrongQuestion> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(WrongQuestion::getTeacherUserId, teacherId)
                .eq(StringUtils.isNotBlank(bo.getSubject()), WrongQuestion::getSubject, bo.getSubject())
                .eq(StringUtils.isNotBlank(bo.getGrade()), WrongQuestion::getGrade, bo.getGrade())
                .eq(StringUtils.isNotBlank(bo.getQuestionType()), WrongQuestion::getQuestionType, bo.getQuestionType())
                .eq(StringUtils.isNotBlank(bo.getKnowledgePoint()), WrongQuestion::getKnowledgePoint, bo.getKnowledgePoint())
                .eq(StringUtils.isNotBlank(bo.getWrongReason()), WrongQuestion::getWrongReason, bo.getWrongReason())
                .like(StringUtils.isNotBlank(bo.getKeyword()), WrongQuestion::getTitle, bo.getKeyword())
                .orderByDesc(WrongQuestion::getCreateTime);
        applyStatusFilter(qw.lambda(), bo);
        applyTimeRange(qw, bo.getStartTime(), bo.getEndTime());

        if (Objects.nonNull(bo.getStudentId())) {
            String statusFilter = bo.getCorrectStatus() == null ? "" : " and wqs.correct_status = " + bo.getCorrectStatus();
            qw.lambda().exists("select 1 from wrong_question_student wqs where wqs.wrong_question_id = wrong_question.id and wqs.student_id = "
                    + bo.getStudentId() + statusFilter);
        }

        IPage<WrongQuestion> iPage = iWrongQuestionService.page(page, qw);
        Long studentId = bo.getStudentId();
        List<WrongQuestionVo> voList = iPage.getRecords().stream()
                .map(question -> toVo(question, studentId))
                .collect(Collectors.toList());
        return PageUtil.copyPage(iPage, voList);
    }

    @Override
    public WrongQuestionVo detail(Long id, Long studentId) {
        hostingContextHelper.requireTeacher();
        WrongQuestion question = requireOwnedQuestion(id);
        if (studentId != null) {
            requireTeacherStudent(studentId);
        }
        return toVo(question, studentId);
    }

    @Override
    public List<SameQuestionVo> sameList(WrongQuestionSameBo bo) {
        hostingContextHelper.requireTeacher();
        int limit = bo.getLimit() == null || bo.getLimit() <= 0 ? 3 : Math.min(bo.getLimit(), AI_SAME_QUESTION_MAX);
        if (Boolean.TRUE.equals(bo.getSkipAi())) {
            return queryLocalSameList(bo, limit);
        }
        if (bo.getWrongQuestionId() != null) {
            WrongQuestion source = requireOwnedQuestion(bo.getWrongQuestionId());
            try {
                List<SameQuestionVo> aiList = generateSameByDoubao(source, limit);
                if (CollectionUtils.isNotEmpty(aiList)) {
                    return aiList;
                }
            } catch (Exception e) {
                log.warn("Doubao same-question generation failed, wrongQuestionId={}", bo.getWrongQuestionId(), e);
                throw new BizException("同款考题生成失败，请稍后重试");
            }
        }
        return queryLocalSameList(bo, limit);
    }

    private List<SameQuestionVo> queryLocalSameList(WrongQuestionSameBo bo, int limit) {
        Long teacherId = hostingContextHelper.getCurrentUserId();
        String subject = bo.getSubject();
        String knowledgePoint = bo.getKnowledgePoint();
        if (bo.getWrongQuestionId() != null) {
            WrongQuestion source = requireOwnedQuestion(bo.getWrongQuestionId());
            subject = source.getSubject();
            knowledgePoint = source.getKnowledgePoint();
        }
        QueryWrapper<WrongQuestion> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(WrongQuestion::getTeacherUserId, teacherId)
                .eq(WrongQuestion::getStatus, WrongQuestionStatus.NORMAL)
                .eq(StringUtils.isNotBlank(subject), WrongQuestion::getSubject, subject)
                .eq(StringUtils.isNotBlank(knowledgePoint), WrongQuestion::getKnowledgePoint, knowledgePoint)
                .ne(bo.getWrongQuestionId() != null, WrongQuestion::getId, bo.getWrongQuestionId())
                .orderByDesc(WrongQuestion::getCreateTime)
                .last("limit " + limit);
        return iWrongQuestionService.list(qw).stream().map(question -> {
            SameQuestionVo vo = new SameQuestionVo();
            BeanUtils.copyProperties(question, vo);
            return vo;
        }).collect(Collectors.toList());
    }

    private List<SameQuestionVo> generateSameByDoubao(WrongQuestion source, int limit) {
        String prompt = buildSameQuestionPrompt(source, limit);
        List<String> referenceImageUrls = splitImageUrls(source.getImageUrls());
        List<String> generatedImageUrls = doubaoImageClient.generateImages(prompt, referenceImageUrls, limit);
        return toSameQuestionList(generatedImageUrls, source, limit);
    }

    private String buildSameQuestionPrompt(WrongQuestion source, int limit) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一名资深学科老师。请根据给定错题，生成").append(limit).append("道考查相同知识点、难度相近的同类练习题图片。\n");
        sb.append("要求：\n");
        sb.append("1. 不要照抄原题，换情境或换数字；\n");
        sb.append("2. 每题图片中需包含完整题干，文字清晰可读，适合打印练习；\n");
        sb.append("3. 不要出现答案和解析，仅展示题目内容。\n");
        sb.append("原题信息：\n");
        sb.append("科目：").append(StringUtils.defaultString(source.getSubject(), "综合")).append('\n');
        sb.append("年级：").append(StringUtils.defaultString(source.getGrade(), "未知")).append('\n');
        sb.append("题型：").append(StringUtils.defaultString(source.getQuestionType(), "未知")).append('\n');
        sb.append("知识点：").append(StringUtils.defaultString(source.getKnowledgePoint(), "未知")).append('\n');
        sb.append("题干：").append(StringUtils.defaultString(source.getTitle(), "")).append('\n');
        return sb.toString();
    }

    private List<SameQuestionVo> toSameQuestionList(List<String> generatedImageUrls, WrongQuestion source, int limit) {
        if (CollectionUtils.isEmpty(generatedImageUrls)) {
            return Collections.emptyList();
        }
        List<SameQuestionVo> result = new ArrayList<>();
        for (int i = 0; i < generatedImageUrls.size() && result.size() < limit; i++) {
            String imageUrl = generatedImageUrls.get(i);
            if (StringUtils.isBlank(imageUrl)) {
                continue;
            }
            SameQuestionVo vo = new SameQuestionVo();
            vo.setTitle("同款考题 " + (result.size() + 1));
            vo.setSubject(source.getSubject());
            vo.setGrade(source.getGrade());
            vo.setKnowledgePoint(source.getKnowledgePoint());
            vo.setQuestionType(source.getQuestionType());
            vo.setImageUrls(imageUrl);
            result.add(vo);
        }
        return result;
    }

    private List<String> splitImageUrls(String imageUrls) {
        if (StringUtils.isBlank(imageUrls)) {
            return Collections.emptyList();
        }
        return Arrays.stream(imageUrls.split(","))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toList());
    }

    @Override
    public StudentErrorBookStatsVo studentStats(Long studentId) {
        hostingContextHelper.requireTeacher();
        StudentProfile profile = requireTeacherStudent(studentId);

        QueryWrapper<WrongQuestionStudent> relQw = new QueryWrapper<>();
        relQw.lambda().eq(WrongQuestionStudent::getStudentId, studentId);
        List<WrongQuestionStudent> relations = iWrongQuestionStudentService.list(relQw);
        if (CollectionUtils.isEmpty(relations)) {
            return emptyStats(profile);
        }

        Set<Long> questionIds = relations.stream()
                .map(WrongQuestionStudent::getWrongQuestionId)
                .collect(Collectors.toSet());
        List<WrongQuestion> questions = iWrongQuestionService.listByIds(questionIds).stream()
                .filter(q -> Objects.equals(q.getStatus(), WrongQuestionStatus.NORMAL)
                        || Objects.equals(q.getStatus(), WrongQuestionStatus.ARCHIVED))
                .collect(Collectors.toList());

        LocalDateTime weekStart = LocalDate.now().with(DayOfWeek.MONDAY).atStartOfDay();
        int weekNewCount = (int) questions.stream()
                .filter(q -> q.getCreateTime() != null && !q.getCreateTime().isBefore(weekStart))
                .count();

        StudentErrorBookStatsVo vo = new StudentErrorBookStatsVo();
        vo.setStudentId(studentId);
        vo.setStudentName(profile.getName());
        vo.setAvatar(profile.getAvatar());
        if (profile.getClassId() != null) {
            OrgClass orgClass = iOrgClassService.getById(profile.getClassId());
            if (orgClass != null) {
                vo.setClassName(orgClass.getName());
            }
        }
        vo.setTotalCount(questions.size());
        vo.setWeekNewCount(weekNewCount);
        vo.setSubjectStats(topStats(questions.stream()
                .map(WrongQuestion::getSubject)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toList())));
        vo.setKnowledgePointStats(topStats(questions.stream()
                .map(WrongQuestion::getKnowledgePoint)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toList())));
        vo.setWrongReasonStats(topStats(questions.stream()
                .map(WrongQuestion::getWrongReason)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toList())));
        return vo;
    }

    private StudentErrorBookStatsVo emptyStats(StudentProfile profile) {
        StudentErrorBookStatsVo vo = new StudentErrorBookStatsVo();
        vo.setStudentId(profile.getId());
        vo.setStudentName(profile.getName());
        vo.setAvatar(profile.getAvatar());
        vo.setTotalCount(0);
        vo.setWeekNewCount(0);
        vo.setSubjectStats(Collections.emptyList());
        vo.setKnowledgePointStats(Collections.emptyList());
        vo.setWrongReasonStats(Collections.emptyList());
        return vo;
    }

    private List<ErrorBookStatItemVo> topStats(List<String> values) {
        Map<String, Long> grouped = values.stream()
                .collect(Collectors.groupingBy(v -> v, Collectors.counting()));
        return grouped.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .limit(TOP_STAT_LIMIT)
                .map(entry -> {
                    ErrorBookStatItemVo item = new ErrorBookStatItemVo();
                    item.setName(entry.getKey());
                    item.setCount(entry.getValue().intValue());
                    return item;
                })
                .collect(Collectors.toList());
    }

    private WrongQuestion requireOwnedQuestion(Long id) {
        WrongQuestion question = iWrongQuestionService.getById(id);
        if (question == null) {
            throw new BizException(HostingError.INFO_NOT_FOUND);
        }
        if (!Objects.equals(question.getTeacherUserId(), hostingContextHelper.getCurrentUserId())) {
            throw new BizException(HostingError.ACCESS_DENIED);
        }
        return question;
    }

    private StudentProfile requireTeacherStudent(Long studentId) {
        StudentProfile profile = iStudentProfileService.getById(studentId);
        if (profile == null) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }
        if (profile.getClassId() != null) {
            hostingContextHelper.validateTeacherClassAccess(profile.getClassId());
        }
        return profile;
    }

    private void applyStatusFilter(LambdaQueryWrapper<WrongQuestion> wrapper, WrongQuestionPageBo bo) {
        if (bo.getStatus() != null) {
            wrapper.eq(WrongQuestion::getStatus, bo.getStatus());
            return;
        }
        // 学员错题本默认含归档；显式 includeArchived=true 同理
        if (bo.getStudentId() != null || Boolean.TRUE.equals(bo.getIncludeArchived())) {
            wrapper.in(WrongQuestion::getStatus, WrongQuestionStatus.NORMAL, WrongQuestionStatus.ARCHIVED);
            return;
        }
        wrapper.eq(WrongQuestion::getStatus, WrongQuestionStatus.NORMAL);
    }

    private void applyTimeRange(QueryWrapper<WrongQuestion> qw, String startTime, String endTime) {
        LocalDateTime start = parseDateTime(startTime, true);
        LocalDateTime end = parseDateTime(endTime, false);
        if (start != null) {
            qw.lambda().ge(WrongQuestion::getCreateTime, start);
        }
        if (end != null) {
            qw.lambda().le(WrongQuestion::getCreateTime, end);
        }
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

    @Override
    public IPage<WrongQuestionCorrectVo> pendingCorrectPage(WrongQuestionCorrectPageBo bo) {
        hostingContextHelper.requireTeacher();
        Long teacherId = hostingContextHelper.getCurrentUserId();
        int correctStatus = bo.getCorrectStatus() == null
                ? WrongQuestionCorrectStatus.SUBMITTED.getCode()
                : bo.getCorrectStatus();
        if (bo.getStudentId() != null) {
            requireTeacherStudent(bo.getStudentId());
        }

        QueryWrapper<WrongQuestion> ownedQw = new QueryWrapper<>();
        ownedQw.lambda().eq(WrongQuestion::getTeacherUserId, teacherId).select(WrongQuestion::getId);
        List<WrongQuestion> owned = iWrongQuestionService.list(ownedQw);
        if (CollectionUtils.isEmpty(owned)) {
            return PageUtil.copyPage(PageUtil.initPage(bo.getPage(), bo.getLimit()), new ArrayList<>());
        }
        List<Long> questionIds = owned.stream().map(WrongQuestion::getId).collect(Collectors.toList());

        Page<WrongQuestionStudent> page = PageUtil.initPage(bo.getPage(), bo.getLimit());
        QueryWrapper<WrongQuestionStudent> qw = new QueryWrapper<>();
        qw.lambda()
                .in(WrongQuestionStudent::getWrongQuestionId, questionIds)
                .eq(WrongQuestionStudent::getCorrectStatus, correctStatus)
                .eq(bo.getStudentId() != null, WrongQuestionStudent::getStudentId, bo.getStudentId())
                .orderByDesc(WrongQuestionStudent::getSubmitTime)
                .orderByDesc(WrongQuestionStudent::getId);
        IPage<WrongQuestionStudent> iPage = iWrongQuestionStudentService.page(page, qw);
        Set<Long> qids = iPage.getRecords().stream().map(WrongQuestionStudent::getWrongQuestionId).collect(Collectors.toSet());
        Set<Long> sids = iPage.getRecords().stream().map(WrongQuestionStudent::getStudentId).collect(Collectors.toSet());
        Map<Long, WrongQuestion> questionMap = CollectionUtils.isEmpty(qids)
                ? Collections.emptyMap()
                : iWrongQuestionService.listByIds(qids).stream()
                .collect(Collectors.toMap(WrongQuestion::getId, q -> q, (a, b) -> a));
        Map<Long, StudentProfile> studentMap = CollectionUtils.isEmpty(sids)
                ? Collections.emptyMap()
                : iStudentProfileService.listByIds(sids).stream()
                .collect(Collectors.toMap(StudentProfile::getId, s -> s, (a, b) -> a));

        List<WrongQuestionCorrectVo> voList = iPage.getRecords().stream()
                .map(rel -> toCorrectVo(rel, questionMap.get(rel.getWrongQuestionId()), studentMap.get(rel.getStudentId())))
                .collect(Collectors.toList());
        if (StringUtils.isNotBlank(bo.getKeyword())) {
            String keyword = bo.getKeyword().trim();
            voList = voList.stream()
                    .filter(vo -> StringUtils.containsIgnoreCase(StringUtils.defaultString(vo.getTitle()), keyword)
                            || StringUtils.containsIgnoreCase(StringUtils.defaultString(vo.getStudentName()), keyword))
                    .collect(Collectors.toList());
        }
        return PageUtil.copyPage(iPage, voList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reviewCorrect(WrongQuestionCorrectReviewBo bo) {
        hostingContextHelper.requireTeacher();
        WrongQuestion question = requireOwnedQuestion(bo.getWrongQuestionId());
        requireTeacherStudent(bo.getStudentId());
        QueryWrapper<WrongQuestionStudent> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(WrongQuestionStudent::getWrongQuestionId, bo.getWrongQuestionId())
                .eq(WrongQuestionStudent::getStudentId, bo.getStudentId())
                .last("limit 1");
        WrongQuestionStudent rel = iWrongQuestionStudentService.getOne(qw);
        if (rel == null) {
            throw new BizException("该学生未关联此错题");
        }
        if (!Objects.equals(rel.getCorrectStatus(), WrongQuestionCorrectStatus.SUBMITTED.getCode())) {
            throw new BizException("当前状态不可批改");
        }
        boolean pass = Boolean.TRUE.equals(bo.getPass());
        LocalDateTime now = LocalDateTime.now();
        rel.setCorrectStatus(pass
                ? WrongQuestionCorrectStatus.PASSED.getCode()
                : WrongQuestionCorrectStatus.REJECTED.getCode());
        rel.setReviewComment(StringUtils.trimToNull(bo.getComment()));
        rel.setReviewTime(now);
        rel.setReviewedBy(hostingContextHelper.getCurrentUserId());
        if (!pass) {
            int retryCount = (rel.getRetryCount() == null ? 0 : rel.getRetryCount()) + 1;
            rel.setRetryCount(retryCount);
            rel.setLastRetryTime(now);
        }
        iWrongQuestionStudentService.updateById(rel);
        notifyParentsReviewResult(question, bo.getStudentId(), pass, rel.getReviewComment());
    }

    @Override
    public int countPendingCorrect() {
        hostingContextHelper.requireTeacher();
        Long teacherId = hostingContextHelper.getCurrentUserId();
        QueryWrapper<WrongQuestion> ownedQw = new QueryWrapper<>();
        ownedQw.lambda().eq(WrongQuestion::getTeacherUserId, teacherId).select(WrongQuestion::getId);
        List<WrongQuestion> owned = iWrongQuestionService.list(ownedQw);
        if (CollectionUtils.isEmpty(owned)) {
            return 0;
        }
        List<Long> questionIds = owned.stream().map(WrongQuestion::getId).collect(Collectors.toList());
        QueryWrapper<WrongQuestionStudent> qw = new QueryWrapper<>();
        qw.lambda()
                .in(WrongQuestionStudent::getWrongQuestionId, questionIds)
                .eq(WrongQuestionStudent::getCorrectStatus, WrongQuestionCorrectStatus.SUBMITTED.getCode());
        return (int) iWrongQuestionStudentService.count(qw);
    }

    @Override
    public int sharePrintToParents(WrongQuestionSharePrintBo bo, String fileUrl) {
        hostingContextHelper.requireTeacher();
        WrongQuestionVo detail = detail(bo.getWrongQuestionId(), null);

        String exportType = StringUtils.defaultIfBlank(bo.getExportType(), "retry");
        String typeLabel = "same".equalsIgnoreCase(exportType) ? "同款考题" : "错题重练本";
        String title = "老师发来" + typeLabel;
        String content = StringUtils.defaultIfBlank(detail.getTitle(), "请打开后自行打印或下载练习");

        List<WrongQuestionShareRecipientBo> recipients = resolveShareRecipients(bo, detail);
        if (CollectionUtils.isEmpty(recipients)) {
            throw new BizException("未找到可通知的家长账号，请确认学员已关联家长");
        }
        int notifyCount = 0;
        Set<String> sentKeys = new HashSet<>();
        for (WrongQuestionShareRecipientBo recipient : recipients) {
            if (recipient == null || recipient.getStudentId() == null || recipient.getParentUserId() == null) {
                continue;
            }
            String key = recipient.getStudentId() + "_" + recipient.getParentUserId();
            if (!sentKeys.add(key)) {
                continue;
            }
            String jumpUrl = buildSharePrintJumpUrl(bo.getWrongQuestionId(), recipient.getStudentId(), exportType, fileUrl);
            hostingNotificationService.send(recipient.getParentUserId(), recipient.getStudentId(),
                    HostingRoleType.PARENT.getCode(), MessageType.ERRORBOOK.getCode(),
                    title, content, "errorbook_print", bo.getWrongQuestionId(), jumpUrl);
            notifyCount++;
        }
        if (notifyCount == 0) {
            throw new BizException("未找到可通知的家长账号，请确认学员已关联家长");
        }
        return notifyCount;
    }

    @Override
    public List<ErrorBookShareParentVo> listShareParents(Long wrongQuestionId) {
        hostingContextHelper.requireTeacher();
        WrongQuestionVo detail = detail(wrongQuestionId, null);
        List<Long> studentIds = CollectionUtils.isEmpty(detail.getStudents())
                ? Collections.emptyList()
                : detail.getStudents().stream()
                .map(StudentBriefVo::getStudentId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(studentIds)) {
            return Collections.emptyList();
        }
        Map<Long, String> studentNameMap = detail.getStudents().stream()
                .filter(s -> s.getStudentId() != null)
                .collect(Collectors.toMap(StudentBriefVo::getStudentId,
                        s -> StringUtils.defaultIfBlank(s.getName(), "--"),
                        (a, b) -> a));
        QueryWrapper<StudentParentRelation> qw = new QueryWrapper<>();
        qw.lambda().in(StudentParentRelation::getStudentId, studentIds)
                .orderByDesc(StudentParentRelation::getIsPrimary)
                .orderByAsc(StudentParentRelation::getId);
        List<StudentParentRelation> relations = iStudentParentRelationService.list(qw);
        if (CollectionUtils.isEmpty(relations)) {
            return Collections.emptyList();
        }
        Set<Long> parentUserIds = relations.stream()
                .map(StudentParentRelation::getParentUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, ParentProfile> parentMap = Collections.emptyMap();
        if (CollectionUtils.isNotEmpty(parentUserIds)) {
            QueryWrapper<ParentProfile> parentQw = new QueryWrapper<>();
            parentQw.lambda().in(ParentProfile::getUserId, parentUserIds);
            parentMap = iParentProfileService.list(parentQw).stream()
                    .filter(p -> p.getUserId() != null)
                    .collect(Collectors.toMap(ParentProfile::getUserId, p -> p, (a, b) -> a));
        }
        List<ErrorBookShareParentVo> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (StudentParentRelation relation : relations) {
            if (relation.getStudentId() == null || relation.getParentUserId() == null) {
                continue;
            }
            String key = relation.getStudentId() + "_" + relation.getParentUserId();
            if (!seen.add(key)) {
                continue;
            }
            ParentProfile parent = parentMap.get(relation.getParentUserId());
            ErrorBookShareParentVo vo = new ErrorBookShareParentVo();
            vo.setStudentId(relation.getStudentId());
            vo.setStudentName(studentNameMap.getOrDefault(relation.getStudentId(), "--"));
            vo.setParentUserId(relation.getParentUserId());
            vo.setParentName(parent == null ? "家长" : StringUtils.defaultIfBlank(parent.getName(), "家长"));
            vo.setParentPhone(parent == null ? "" : StringUtils.defaultString(parent.getPhone()));
            vo.setRelation(StringUtils.defaultIfBlank(relation.getRelation(), ""));
            vo.setPrimary(Objects.equals(relation.getIsPrimary(), 1));
            result.add(vo);
        }
        return result;
    }

    private List<WrongQuestionShareRecipientBo> resolveShareRecipients(WrongQuestionSharePrintBo bo, WrongQuestionVo detail) {
        if (CollectionUtils.isNotEmpty(bo.getRecipients())) {
            Set<Long> allowedStudentIds = CollectionUtils.isEmpty(detail.getStudents())
                    ? Collections.emptySet()
                    : detail.getStudents().stream()
                    .map(StudentBriefVo::getStudentId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            List<WrongQuestionShareRecipientBo> result = new ArrayList<>();
            for (WrongQuestionShareRecipientBo item : bo.getRecipients()) {
                if (item == null || item.getStudentId() == null || item.getParentUserId() == null) {
                    continue;
                }
                if (!allowedStudentIds.contains(item.getStudentId())) {
                    throw new BizException("所选学员未关联该错题");
                }
                requireTeacherStudent(item.getStudentId());
                QueryWrapper<StudentParentRelation> qw = new QueryWrapper<>();
                qw.lambda()
                        .eq(StudentParentRelation::getStudentId, item.getStudentId())
                        .eq(StudentParentRelation::getParentUserId, item.getParentUserId())
                        .last("limit 1");
                if (iStudentParentRelationService.getOne(qw) == null) {
                    throw new BizException("所选家长未绑定对应学员");
                }
                result.add(item);
            }
            return result;
        }

        List<Long> studentIds = bo.getStudentIds();
        if (CollectionUtils.isEmpty(studentIds) && CollectionUtils.isNotEmpty(detail.getStudents())) {
            studentIds = detail.getStudents().stream()
                    .map(StudentBriefVo::getStudentId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());
        }
        if (CollectionUtils.isEmpty(studentIds)) {
            throw new BizException("该错题尚未关联学员，无法发给家长");
        }
        Set<Long> parentFilter = CollectionUtils.isEmpty(bo.getParentUserIds())
                ? null
                : new HashSet<>(bo.getParentUserIds());
        List<WrongQuestionShareRecipientBo> result = new ArrayList<>();
        for (Long studentId : studentIds) {
            QueryWrapper<StudentParentRelation> qw = new QueryWrapper<>();
            qw.lambda().eq(StudentParentRelation::getStudentId, studentId);
            for (StudentParentRelation relation : iStudentParentRelationService.list(qw)) {
                if (relation.getParentUserId() == null) {
                    continue;
                }
                if (parentFilter != null && !parentFilter.contains(relation.getParentUserId())) {
                    continue;
                }
                WrongQuestionShareRecipientBo item = new WrongQuestionShareRecipientBo();
                item.setStudentId(studentId);
                item.setParentUserId(relation.getParentUserId());
                result.add(item);
            }
        }
        return result;
    }

    private String buildSharePrintJumpUrl(Long wrongQuestionId, Long studentId, String exportType, String fileUrl) {
        StringBuilder jump = new StringBuilder("/packageCenter/pages/errorbook/print?id=")
                .append(wrongQuestionId)
                .append("&studentId=").append(studentId)
                .append("&exportType=").append(exportType);
        if (StringUtils.isNotBlank(fileUrl)) {
            try {
                jump.append("&fileUrl=").append(java.net.URLEncoder.encode(fileUrl, "UTF-8"));
            } catch (Exception ignored) {
                jump.append("&fileUrl=").append(fileUrl);
            }
        }
        return jump.toString();
    }

    private void saveStudentRelations(Long questionId, List<Long> studentIds) {
        if (CollectionUtils.isEmpty(studentIds)) {
            return;
        }
        for (Long studentId : studentIds) {
            requireTeacherStudent(studentId);
            WrongQuestionStudent rel = new WrongQuestionStudent();
            rel.setWrongQuestionId(questionId);
            rel.setStudentId(studentId);
            rel.setRetryCount(0);
            rel.setCorrectStatus(WrongQuestionCorrectStatus.PENDING.getCode());
            iWrongQuestionStudentService.save(rel);
        }
    }

    private void removeStudentRelations(Long questionId) {
        QueryWrapper<WrongQuestionStudent> qw = new QueryWrapper<>();
        qw.lambda().eq(WrongQuestionStudent::getWrongQuestionId, questionId);
        iWrongQuestionStudentService.remove(qw);
    }

    private WrongQuestionVo toVo(WrongQuestion question, Long studentId) {
        WrongQuestionVo vo = new WrongQuestionVo();
        BeanUtils.copyProperties(question, vo);
        QueryWrapper<WrongQuestionStudent> sqw = new QueryWrapper<>();
        sqw.lambda().eq(WrongQuestionStudent::getWrongQuestionId, question.getId());
        List<WrongQuestionStudent> rels = iWrongQuestionStudentService.list(sqw);
        if (studentId != null && CollectionUtils.isNotEmpty(rels)) {
            rels.stream()
                    .filter(rel -> Objects.equals(rel.getStudentId(), studentId))
                    .findFirst()
                    .ifPresent(rel -> fillCorrectFields(vo, rel));
        }
        if (CollectionUtils.isNotEmpty(rels)) {
            int passedCount = 0;
            int submittedCount = 0;
            for (WrongQuestionStudent rel : rels) {
                WrongQuestionCorrectStatus status = WrongQuestionCorrectStatus.of(rel.getCorrectStatus());
                if (status == WrongQuestionCorrectStatus.PASSED) {
                    passedCount += 1;
                } else if (status == WrongQuestionCorrectStatus.SUBMITTED) {
                    submittedCount += 1;
                }
            }
            vo.setPassedCount(passedCount);
            vo.setSubmittedCount(submittedCount);
            vo.setAllStudentsPassed(passedCount == rels.size());

            List<Long> studentIds = rels.stream().map(WrongQuestionStudent::getStudentId).collect(Collectors.toList());
            Map<Long, WrongQuestionStudent> relMap = rels.stream()
                    .collect(Collectors.toMap(WrongQuestionStudent::getStudentId, r -> r, (a, b) -> a));
            List<StudentBriefVo> students = iStudentProfileService.listByIds(studentIds).stream().map(s -> {
                StudentBriefVo sv = new StudentBriefVo();
                sv.setStudentId(s.getId());
                sv.setName(s.getName());
                sv.setAvatar(HostingAvatarHelper.resolve(s.getAvatar()));
                WrongQuestionStudent rel = relMap.get(s.getId());
                if (rel != null) {
                    WrongQuestionCorrectStatus status = WrongQuestionCorrectStatus.of(rel.getCorrectStatus());
                    sv.setCorrectStatus(status.getCode());
                    sv.setCorrectStatusText(status.getDesc());
                }
                return sv;
            }).collect(Collectors.toList());
            vo.setStudents(students);
        } else {
            vo.setStudents(new ArrayList<>());
            vo.setPassedCount(0);
            vo.setSubmittedCount(0);
            vo.setAllStudentsPassed(false);
        }
        vo.setFieldValues(WrongQuestionFieldHelper.extractFieldValues(question));
        return vo;
    }

    private void fillCorrectFields(WrongQuestionVo vo, WrongQuestionStudent rel) {
        vo.setRetryCount(rel.getRetryCount());
        vo.setLastRetryTime(rel.getLastRetryTime());
        WrongQuestionCorrectStatus status = WrongQuestionCorrectStatus.of(rel.getCorrectStatus());
        vo.setCorrectStatus(status.getCode());
        vo.setCorrectStatusText(status.getDesc());
        vo.setCorrectImageUrls(rel.getCorrectImageUrls());
        vo.setSubmitTime(rel.getSubmitTime());
        vo.setReviewComment(rel.getReviewComment());
        vo.setReviewTime(rel.getReviewTime());
    }

    private WrongQuestionCorrectVo toCorrectVo(WrongQuestionStudent rel, WrongQuestion question, StudentProfile student) {
        WrongQuestionCorrectVo vo = new WrongQuestionCorrectVo();
        vo.setRelationId(rel.getId());
        vo.setWrongQuestionId(rel.getWrongQuestionId());
        vo.setStudentId(rel.getStudentId());
        if (student != null) {
            vo.setStudentName(student.getName());
            vo.setStudentAvatar(HostingAvatarHelper.resolve(student.getAvatar()));
        }
        if (question != null) {
            vo.setTitle(question.getTitle());
            vo.setSubject(question.getSubject());
            vo.setGrade(question.getGrade());
            vo.setImageUrls(question.getImageUrls());
            vo.setCreateTime(question.getCreateTime());
        }
        WrongQuestionCorrectStatus status = WrongQuestionCorrectStatus.of(rel.getCorrectStatus());
        vo.setCorrectStatus(status.getCode());
        vo.setCorrectStatusText(status.getDesc());
        vo.setCorrectImageUrls(rel.getCorrectImageUrls());
        vo.setRetryCount(rel.getRetryCount());
        vo.setSubmitTime(rel.getSubmitTime());
        vo.setReviewComment(rel.getReviewComment());
        vo.setReviewTime(rel.getReviewTime());
        return vo;
    }

    private void notifyParentsNewWrongQuestion(WrongQuestion question, List<Long> studentIds) {
        if (question == null || CollectionUtils.isEmpty(studentIds)) {
            return;
        }
        String title = "待订正错题";
        String content = StringUtils.defaultIfBlank(question.getTitle(), "老师布置了一道错题订正");
        for (Long studentId : studentIds) {
            String jumpUrl = "/packageCenter/pages/errorbook/detail?id=" + question.getId() + "&studentId=" + studentId;
            notifyParents(studentId, title, content, "errorbook", question.getId(), jumpUrl);
        }
    }

    private void notifyParentsReviewResult(WrongQuestion question, Long studentId, boolean pass, String comment) {
        String title = pass ? "错题订正已通过" : "错题需要再订正";
        String content = StringUtils.isNotBlank(comment)
                ? comment
                : (pass ? "老师已确认掌握" : "请按评语重新拍照提交");
        String jumpUrl = "/packageCenter/pages/errorbook/detail?id=" + question.getId() + "&studentId=" + studentId;
        notifyParents(studentId, title, content, "errorbook_review", System.currentTimeMillis(), jumpUrl);
    }

    private void notifyParents(Long studentId, String title, String content, String bizType, Long bizId, String jumpUrl) {
        QueryWrapper<StudentParentRelation> qw = new QueryWrapper<>();
        qw.lambda().eq(StudentParentRelation::getStudentId, studentId);
        Set<Long> notified = new HashSet<>();
        for (StudentParentRelation relation : iStudentParentRelationService.list(qw)) {
            if (!notified.add(relation.getParentUserId())) {
                continue;
            }
            hostingNotificationService.send(relation.getParentUserId(), studentId,
                    HostingRoleType.PARENT.getCode(), MessageType.ERRORBOOK.getCode(),
                    title, content, bizType, bizId, jumpUrl);
        }
    }
}
