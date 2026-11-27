package com.sqx.app.hosting.errorbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sqx.app.hosting.db.service.IStudentProfileService;
import com.sqx.app.hosting.db.service.IWrongQuestionService;
import com.sqx.app.hosting.db.service.IWrongQuestionStudentService;
import com.sqx.app.hosting.domain.bo.WrongQuestionCorrectSubmitBo;
import com.sqx.app.hosting.domain.bo.WrongQuestionExportBo;
import com.sqx.app.hosting.domain.bo.WrongQuestionPageBo;
import com.sqx.app.hosting.domain.entity.WrongQuestion;
import com.sqx.app.hosting.domain.entity.WrongQuestionStudent;
import com.sqx.app.hosting.domain.vo.ErrorBookExportVo;
import com.sqx.app.hosting.domain.vo.StudentBriefVo;
import com.sqx.app.hosting.domain.vo.WrongQuestionVo;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.enums.MessageType;
import com.sqx.app.hosting.enums.WrongQuestionCorrectStatus;
import com.sqx.app.hosting.enums.WrongQuestionStatus;
import com.sqx.app.hosting.errorbook.service.ErrorBookExportService;
import com.sqx.app.hosting.errorbook.service.ParentErrorBookService;
import com.sqx.app.hosting.message.service.HostingNotificationService;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.app.hosting.utils.WrongQuestionFieldHelper;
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
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class ParentErrorBookServiceImpl implements ParentErrorBookService {

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private IWrongQuestionService wrongQuestionService;
    @Resource
    private IWrongQuestionStudentService wrongQuestionStudentService;
    @Resource
    private IStudentProfileService studentProfileService;
    @Resource
    private HostingNotificationService hostingNotificationService;
    @Resource
    private ErrorBookExportService errorBookExportService;

    @Override
    public IPage<WrongQuestionVo> list(WrongQuestionPageBo bo) {
        hostingContextHelper.requireParent();
        if (bo.getStudentId() == null) {
            throw new BizException("studentId不能为空");
        }
        hostingContextHelper.validateParentStudentAccess(bo.getStudentId());

        Page<WrongQuestion> page = PageUtil.initPage(bo.getPage(), bo.getLimit());
        QueryWrapper<WrongQuestion> qw = new QueryWrapper<>();
        String statusFilter = "";
        if (bo.getCorrectStatus() != null) {
            statusFilter = " and wqs.correct_status = " + bo.getCorrectStatus();
        }
        qw.lambda()
                .eq(StringUtils.isNotBlank(bo.getSubject()), WrongQuestion::getSubject, bo.getSubject())
                .eq(StringUtils.isNotBlank(bo.getGrade()), WrongQuestion::getGrade, bo.getGrade())
                // 正常 + 已归档都可见（归档后仍按订正状态展示历史）
                .in(WrongQuestion::getStatus, WrongQuestionStatus.NORMAL, WrongQuestionStatus.ARCHIVED)
                .like(StringUtils.isNotBlank(bo.getKeyword()), WrongQuestion::getTitle, bo.getKeyword())
                .exists("select 1 from wrong_question_student wqs where wqs.wrong_question_id = wrong_question.id and wqs.student_id = "
                        + bo.getStudentId() + statusFilter)
                .orderByDesc(WrongQuestion::getCreateTime);
        IPage<WrongQuestion> iPage = wrongQuestionService.page(page, qw);
        List<WrongQuestionVo> voList = iPage.getRecords().stream()
                .map(question -> toVo(question, bo.getStudentId()))
                .collect(Collectors.toList());
        return PageUtil.copyPage(iPage, voList);
    }

    @Override
    public WrongQuestionVo detail(Long id, Long studentId) {
        hostingContextHelper.requireParent();
        Long resolvedStudentId = resolveStudentId(id, studentId);
        hostingContextHelper.validateParentStudentAccess(resolvedStudentId);
        WrongQuestion question = wrongQuestionService.getById(id);
        if (question == null
                || (!Objects.equals(question.getStatus(), WrongQuestionStatus.NORMAL)
                && !Objects.equals(question.getStatus(), WrongQuestionStatus.ARCHIVED))) {
            throw new BizException(HostingError.INFO_NOT_FOUND);
        }
        WrongQuestionStudent rel = requireRelation(id, resolvedStudentId);
        if (rel == null) {
            throw new BizException(HostingError.ACCESS_DENIED);
        }
        return toVo(question, resolvedStudentId);
    }

    @Override
    public ErrorBookExportVo export(WrongQuestionExportBo bo) {
        hostingContextHelper.requireParent();
        if (bo.getStudentId() == null) {
            throw new BizException("studentId不能为空");
        }
        WrongQuestionVo detail = detail(bo.getWrongQuestionId(), bo.getStudentId());
        // 家长端默认可打重练本；同款需老师先生成后再带 sameQuestions 或走老师分享
        if (StringUtils.isBlank(bo.getExportType())) {
            bo.setExportType("retry");
        }
        return errorBookExportService.exportWithDetail(detail, bo);
    }

    /**
     * 兼容旧前端未传 studentId：从当前家长可访问、且已关联该错题的孩子中解析。
     */
    private Long resolveStudentId(Long questionId, Long studentId) {
        if (studentId != null) {
            return studentId;
        }
        List<Long> parentStudentIds = hostingContextHelper.getParentStudentIds();
        if (CollectionUtils.isEmpty(parentStudentIds)) {
            throw new BizException("studentId不能为空");
        }
        QueryWrapper<WrongQuestionStudent> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(WrongQuestionStudent::getWrongQuestionId, questionId)
                .in(WrongQuestionStudent::getStudentId, parentStudentIds)
                .orderByAsc(WrongQuestionStudent::getId);
        List<WrongQuestionStudent> rels = wrongQuestionStudentService.list(qw);
        if (CollectionUtils.isEmpty(rels)) {
            throw new BizException(HostingError.ACCESS_DENIED);
        }
        return rels.get(0).getStudentId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void submitCorrect(WrongQuestionCorrectSubmitBo bo) {
        hostingContextHelper.requireParent();
        hostingContextHelper.validateParentStudentAccess(bo.getStudentId());
        WrongQuestion question = wrongQuestionService.getById(bo.getWrongQuestionId());
        if (question == null || !Objects.equals(question.getStatus(), 1)) {
            throw new BizException(HostingError.INFO_NOT_FOUND);
        }
        WrongQuestionStudent rel = requireRelation(bo.getWrongQuestionId(), bo.getStudentId());
        if (rel == null) {
            throw new BizException(HostingError.ACCESS_DENIED);
        }
        Integer status = rel.getCorrectStatus() == null
                ? WrongQuestionCorrectStatus.PENDING.getCode()
                : rel.getCorrectStatus();
        if (!Objects.equals(status, WrongQuestionCorrectStatus.PENDING.getCode())
                && !Objects.equals(status, WrongQuestionCorrectStatus.REJECTED.getCode())) {
            throw new BizException("当前状态不可提交订正");
        }
        String imageUrls = normalizeImageUrls(bo.getImageUrls());
        if (StringUtils.isBlank(imageUrls)) {
            throw new BizException("请上传订正图片");
        }
        LocalDateTime now = LocalDateTime.now();
        rel.setCorrectImageUrls(imageUrls);
        rel.setCorrectStatus(WrongQuestionCorrectStatus.SUBMITTED.getCode());
        rel.setSubmitTime(now);
        rel.setReviewComment(null);
        rel.setReviewTime(null);
        rel.setReviewedBy(null);
        wrongQuestionStudentService.updateById(rel);

        String jumpUrl = "/packageWork/pages/error/review?wrongQuestionId=" + question.getId()
                + "&studentId=" + bo.getStudentId();
        // bizId 用时间戳，避免重复提交时被消息去重吞掉
        hostingNotificationService.notifyTeachersByStudent(
                bo.getStudentId(),
                MessageType.ERRORBOOK.getCode(),
                "错题订正已提交",
                StringUtils.defaultIfBlank(question.getTitle(), "请及时核销"),
                "errorbook_submit",
                System.currentTimeMillis(),
                jumpUrl);
    }

    private WrongQuestionStudent requireRelation(Long questionId, Long studentId) {
        QueryWrapper<WrongQuestionStudent> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(WrongQuestionStudent::getWrongQuestionId, questionId)
                .eq(WrongQuestionStudent::getStudentId, studentId)
                .last("limit 1");
        return wrongQuestionStudentService.getOne(qw);
    }

    private WrongQuestionVo toVo(WrongQuestion question, Long studentId) {
        WrongQuestionVo vo = new WrongQuestionVo();
        BeanUtils.copyProperties(question, vo);
        QueryWrapper<WrongQuestionStudent> sqw = new QueryWrapper<>();
        sqw.lambda().eq(WrongQuestionStudent::getWrongQuestionId, question.getId());
        List<WrongQuestionStudent> rels = wrongQuestionStudentService.list(sqw);
        if (CollectionUtils.isNotEmpty(rels)) {
            List<Long> studentIds = rels.stream().map(WrongQuestionStudent::getStudentId).collect(Collectors.toList());
            List<StudentBriefVo> students = studentProfileService.listByIds(studentIds).stream().map(s -> {
                StudentBriefVo sv = new StudentBriefVo();
                sv.setStudentId(s.getId());
                sv.setName(s.getName());
                sv.setAvatar(s.getAvatar());
                rels.stream()
                        .filter(rel -> Objects.equals(rel.getStudentId(), s.getId()))
                        .findFirst()
                        .ifPresent(rel -> fillStudentCorrect(sv, rel));
                return sv;
            }).collect(Collectors.toList());
            vo.setStudents(students);
            if (studentId != null) {
                rels.stream()
                        .filter(rel -> Objects.equals(rel.getStudentId(), studentId))
                        .findFirst()
                        .ifPresent(rel -> fillQuestionCorrect(vo, rel));
            }
        } else {
            vo.setStudents(new ArrayList<>());
        }
        vo.setFieldValues(WrongQuestionFieldHelper.extractFieldValues(question));
        return vo;
    }

    private void fillQuestionCorrect(WrongQuestionVo vo, WrongQuestionStudent rel) {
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

    private void fillStudentCorrect(StudentBriefVo vo, WrongQuestionStudent rel) {
        WrongQuestionCorrectStatus status = WrongQuestionCorrectStatus.of(rel.getCorrectStatus());
        vo.setCorrectStatus(status.getCode());
        vo.setCorrectStatusText(status.getDesc());
    }

    private String normalizeImageUrls(String raw) {
        if (StringUtils.isBlank(raw)) {
            return "";
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(StringUtils::isNotBlank)
                .limit(3)
                .collect(Collectors.joining(","));
    }
}
