package com.sqx.app.hosting.leave.controller;

import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.constants.HostingConstant;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.hosting.domain.bo.LeaveApplyBo;
import com.sqx.app.hosting.domain.bo.LeaveInfoBo;
import com.sqx.app.hosting.domain.bo.ParentLeavePageBo;
import com.sqx.app.hosting.domain.vo.LeaveVo;
import com.sqx.app.hosting.leave.service.ParentLeaveService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 家长端请假申请接口。
 */
@Tag(name = "托管-家长请假", description = "家长端请假申请")
@RestController
@RequestMapping(HostingConstant.HOSTING_PARENT_PREFIX + "/leave")
public class ParentLeaveController {

    @Resource
    private ParentLeaveService parentLeaveService;

    /**
     * 提交孩子请假申请
     */
    @Operation(summary = "请假申请")
    @Login
    @PostMapping("apply")
    public Result<Void> apply(@RequestBody @Validated LeaveApplyBo bo) {
        parentLeaveService.apply(bo);
        return Result.success();
    }

    /**
     * 查询孩子请假记录与审批结果
     */
    @Operation(summary = "请假记录")
    @Login
    @PostMapping("list")
    public Result<IPage<LeaveVo>> list(@RequestBody @Validated ParentLeavePageBo bo) {
        return Result.success(parentLeaveService.list(bo));
    }

    /**
     * 查询请假详情
     */
    @Operation(summary = "请假详情")
    @Login
    @PostMapping("detail")
    public Result<LeaveVo> detail(@RequestBody @Validated LeaveInfoBo bo) {
        return Result.success(parentLeaveService.detail(bo.getLeaveId()));
    }

    /**
     * 撤销待审批请假
     */
    @Operation(summary = "撤销请假")
    @Login
    @PostMapping("cancel")
    public Result<Void> cancel(@RequestBody @Validated LeaveInfoBo bo) {
        parentLeaveService.cancel(bo.getLeaveId());
        return Result.success();
    }
}
