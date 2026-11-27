package com.sqx.app.hosting.pickup.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.bo.PickupBatchVerifyBo;
import com.sqx.app.hosting.domain.bo.PickupPageBo;
import com.sqx.app.hosting.domain.bo.PickupPendingPageBo;
import com.sqx.app.hosting.domain.bo.PickupVerifyBo;
import com.sqx.app.hosting.domain.bo.TeacherTempPickupBo;
import com.sqx.app.hosting.domain.vo.PickupDetailVo;
import com.sqx.app.hosting.domain.vo.PickupRecordVo;
import com.sqx.app.hosting.domain.vo.PickupVo;
import com.sqx.app.hosting.pickup.service.TeacherPickupService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 教师端离托接送接口，支持待接送列表、核验与记录查询。
 */
@Tag(name = "托管-教师接送", description = "教师端离托接送")
@RestController
@RequestMapping(HostingConstant.HOSTING_TEACHER_PREFIX + "/pickup")
public class TeacherPickupController {

    @Resource
    private TeacherPickupService teacherPickupService;

    /**
     * 分页查询待接送学生列表
     */
    @Operation(summary = "待接送列表")
    @Login
    @PostMapping("pending")
    public Result<IPage<PickupVo>> pending(@RequestBody @Validated PickupPendingPageBo bo) {
        return Result.success(teacherPickupService.pending(bo));
    }

    /**
     * 分页查询待接送学生列表（GET 兼容，建议改用 POST）
     */
    @Operation(summary = "待接送列表(GET)")
    @Login
    @GetMapping("pending")
    public Result<IPage<PickupVo>> pendingGet(@RequestParam(required = false) Long classId,
                                              @RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) Long page,
                                              @RequestParam(required = false) Long limit) {
        PickupPendingPageBo bo = new PickupPendingPageBo();
        bo.setClassId(classId);
        bo.setKeyword(keyword);
        bo.setPage(page);
        bo.setLimit(limit);
        return Result.success(teacherPickupService.pending(bo));
    }

    /**
     * 查询接送核验详情
     */
    @Operation(summary = "接送核验详情")
    @Login
    @GetMapping("detail")
    public Result<PickupDetailVo> detail(@RequestParam Long pickupRequestId) {
        return Result.success(teacherPickupService.detail(pickupRequestId));
    }

    /**
     * 教师登记临时接送
     */
    @Operation(summary = "临时接送登记")
    @Login
    @PostMapping("temp")
    public Result<PickupVo> temp(@RequestBody @Validated TeacherTempPickupBo bo) {
        return Result.success(teacherPickupService.tempPickup(bo));
    }

    /**
     * 接送身份核验并放行
     */
    @Operation(summary = "接送核验")
    @Login
    @PostMapping("verify")
    public Result<PickupRecordVo> verify(@RequestBody @Validated PickupVerifyBo bo) {
        return Result.success(teacherPickupService.verify(bo));
    }

    /**
     * 批量确认接走
     */
    @Operation(summary = "批量确认接走")
    @Login
    @PostMapping("batchVerify")
    public Result<Void> batchVerify(@RequestBody @Validated PickupBatchVerifyBo bo) {
        teacherPickupService.batchVerify(bo);
        return Result.success();
    }

    /**
     * 分页查询接送记录
     */
    @Operation(summary = "接送记录")
    @Login
    @PostMapping("records")
    public Result<IPage<PickupRecordVo>> records(@RequestBody @Validated PickupPageBo bo) {
        return Result.success(teacherPickupService.records(bo));
    }
}
