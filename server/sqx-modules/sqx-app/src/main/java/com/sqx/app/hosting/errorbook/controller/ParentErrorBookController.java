package com.sqx.app.hosting.errorbook.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.bo.WrongQuestionCorrectSubmitBo;
import com.sqx.app.hosting.domain.bo.WrongQuestionExportBo;
import com.sqx.app.hosting.domain.bo.WrongQuestionPageBo;
import com.sqx.app.hosting.domain.vo.ErrorBookExportVo;
import com.sqx.app.hosting.domain.vo.WrongQuestionVo;
import com.sqx.app.hosting.errorbook.service.ParentErrorBookService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 家长端错题本查看与订正提交接口。
 */
@Tag(name = "托管-家长错题本", description = "家长端错题本")
@RestController
@RequestMapping(HostingConstant.HOSTING_PARENT_PREFIX + "/errorbook")
public class ParentErrorBookController {

    @Resource
    private ParentErrorBookService parentErrorBookService;

    @Operation(summary = "错题列表")
    @Login
    @PostMapping("list")
    public Result<IPage<WrongQuestionVo>> list(@RequestBody @Validated WrongQuestionPageBo bo) {
        return Result.success(parentErrorBookService.list(bo));
    }

    @Operation(summary = "错题详情")
    @Login
    @GetMapping("detail")
    public Result<WrongQuestionVo> detail(@RequestParam Long id,
                                          @RequestParam(required = false) Long studentId) {
        return Result.success(parentErrorBookService.detail(id, studentId));
    }

    @Operation(summary = "提交错题订正")
    @Login
    @PostMapping("submitCorrect")
    public Result<Void> submitCorrect(@RequestBody @Validated WrongQuestionCorrectSubmitBo bo) {
        parentErrorBookService.submitCorrect(bo);
        return Result.success();
    }

    @Operation(summary = "导出练习卷（家长可打印/下载）")
    @Login
    @PostMapping("export")
    public Result<ErrorBookExportVo> export(@RequestBody @Validated WrongQuestionExportBo bo) {
        return Result.success(parentErrorBookService.export(bo));
    }
}
