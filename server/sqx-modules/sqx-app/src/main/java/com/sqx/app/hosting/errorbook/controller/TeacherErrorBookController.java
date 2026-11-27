package com.sqx.app.hosting.errorbook.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.bo.*;
import com.sqx.app.hosting.domain.vo.ErrorBookExportVo;
import com.sqx.app.hosting.domain.vo.ErrorBookShareParentVo;
import com.sqx.app.hosting.domain.vo.SameQuestionVo;
import com.sqx.app.hosting.domain.vo.StudentErrorBookStatsVo;
import com.sqx.app.hosting.domain.vo.WrongQuestionCorrectVo;
import com.sqx.app.hosting.domain.vo.WrongQuestionOcrVo;
import com.sqx.app.hosting.domain.vo.WrongQuestionRetryVo;
import com.sqx.app.hosting.domain.vo.WrongQuestionVo;
import com.sqx.app.hosting.errorbook.service.ErrorBookExportService;
import com.sqx.app.hosting.errorbook.service.ErrorBookOcrService;
import com.sqx.app.hosting.errorbook.service.TeacherErrorBookService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.apache.commons.lang3.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

/**
 * 教师端错题本接口，支持录入、查询与详情。
 */
@Tag(name = "托管-教师错题本", description = "教师端错题本")
@RestController
@RequestMapping(HostingConstant.HOSTING_TEACHER_PREFIX + "/errorbook")
public class TeacherErrorBookController {

    @Resource
    private TeacherErrorBookService teacherErrorBookService;
    @Resource
    private ErrorBookOcrService errorBookOcrService;
    @Resource
    private ErrorBookExportService errorBookExportService;

    @Operation(summary = "OCR识别错题")
    @Login
    @PostMapping("ocr")
    public Result<WrongQuestionOcrVo> ocr(@RequestBody @Validated WrongQuestionOcrBo bo) {
        return Result.success(errorBookOcrService.recognize(bo));
    }

    @Operation(summary = "录入错题")
    @Login
    @PostMapping("save")
    public Result<Void> save(@RequestBody @Validated WrongQuestionSaveBo bo) {
        teacherErrorBookService.save(bo);
        return Result.success();
    }

    @Operation(summary = "更新错题")
    @Login
    @PostMapping("update")
    public Result<Void> update(@RequestBody @Validated WrongQuestionUpdateBo bo) {
        teacherErrorBookService.update(bo);
        return Result.success();
    }

    @Operation(summary = "删除错题")
    @Login
    @PostMapping("delete")
    public Result<Void> delete(@RequestBody @Validated WrongQuestionIdBo bo) {
        teacherErrorBookService.delete(bo);
        return Result.success();
    }

    @Operation(summary = "归档错题")
    @Login
    @PostMapping("archive")
    public Result<Void> archive(@RequestBody @Validated WrongQuestionArchiveBo bo) {
        teacherErrorBookService.archive(bo);
        return Result.success();
    }

    @Operation(summary = "记录重练")
    @Login
    @PostMapping("retry")
    public Result<WrongQuestionRetryVo> retry(@RequestBody @Validated WrongQuestionRetryBo bo) {
        return Result.success(teacherErrorBookService.retry(bo));
    }

    @Operation(summary = "错题列表")
    @Login
    @PostMapping("list")
    public Result<IPage<WrongQuestionVo>> list(@RequestBody @Validated WrongQuestionPageBo bo) {
        return Result.success(teacherErrorBookService.list(bo));
    }

    @Operation(summary = "错题详情")
    @Login
    @GetMapping("detail")
    public Result<WrongQuestionVo> detail(@RequestParam Long id,
                                          @RequestParam(required = false) Long studentId) {
        return Result.success(teacherErrorBookService.detail(id, studentId));
    }

    @Operation(summary = "学生错题学情统计")
    @Login
    @GetMapping("student/stats")
    public Result<StudentErrorBookStatsVo> studentStats(@RequestParam Long studentId) {
        return Result.success(teacherErrorBookService.studentStats(studentId));
    }

    @Operation(summary = "同款考题")
    @Login
    @PostMapping("same")
    public Result<List<SameQuestionVo>> same(@RequestBody WrongQuestionSameBo bo) {
        return Result.success(teacherErrorBookService.sameList(bo));
    }

    @Operation(summary = "导出重练本/同款考题（HTML）")
    @Login
    @PostMapping("export")
    public Result<ErrorBookExportVo> export(@RequestBody @Validated WrongQuestionExportBo bo) {
        return Result.success(errorBookExportService.export(bo));
    }

    @Operation(summary = "练习卷发给家长（站内通知，家长可打印/下载）")
    @Login
    @PostMapping("sharePrint")
    public Result<Integer> sharePrint(@RequestBody @Validated WrongQuestionSharePrintBo bo) {
        WrongQuestionVo detail = teacherErrorBookService.detail(bo.getWrongQuestionId(), null);
        WrongQuestionExportBo exportBo = new WrongQuestionExportBo();
        exportBo.setWrongQuestionId(bo.getWrongQuestionId());
        exportBo.setExportType(bo.getExportType());
        exportBo.setLimit(bo.getLimit());
        exportBo.setSameQuestions(bo.getSameQuestions());
        ErrorBookExportVo exportVo = errorBookExportService.exportWithDetail(detail, exportBo);
        String fileUrl = exportVo == null ? null
                : StringUtils.defaultIfBlank(exportVo.getFileUrl(), exportVo.getPrintUrl());
        return Result.success(teacherErrorBookService.sharePrintToParents(bo, fileUrl));
    }

    @Operation(summary = "练习卷可选家长列表")
    @Login
    @GetMapping("shareParents")
    public Result<List<ErrorBookShareParentVo>> shareParents(@RequestParam Long wrongQuestionId) {
        return Result.success(teacherErrorBookService.listShareParents(wrongQuestionId));
    }

    @Operation(summary = "待核销错题分页")
    @Login
    @PostMapping("pendingCorrect/page")
    public Result<IPage<WrongQuestionCorrectVo>> pendingCorrectPage(@RequestBody @Validated WrongQuestionCorrectPageBo bo) {
        return Result.success(teacherErrorBookService.pendingCorrectPage(bo));
    }

    @Operation(summary = "批改错题订正")
    @Login
    @PostMapping("reviewCorrect")
    public Result<Void> reviewCorrect(@RequestBody @Validated WrongQuestionCorrectReviewBo bo) {
        teacherErrorBookService.reviewCorrect(bo);
        return Result.success();
    }

    @Operation(summary = "待核销错题数量")
    @Login
    @GetMapping("pendingCorrect/count")
    public Result<Integer> pendingCorrectCount() {
        return Result.success(teacherErrorBookService.countPendingCorrect());
    }
}
