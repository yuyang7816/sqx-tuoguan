package com.sqx.app.hosting.leave.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.bo.LeaveApproveBo;
import com.sqx.app.hosting.domain.bo.LeaveInfoBo;
import com.sqx.app.hosting.domain.bo.LeavePageBo;
import com.sqx.app.hosting.domain.vo.LeaveVo;
import com.sqx.app.hosting.leave.service.TeacherLeaveService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 教师端请假审批接口。
 */
@Tag(name = "托管-教师请假", description = "教师端请假审批")
@RestController
@RequestMapping(HostingConstant.HOSTING_TEACHER_PREFIX + "/leave")
public class TeacherLeaveController {

    @Resource
    private TeacherLeaveService teacherLeaveService;

    /**
     * 分页查询待审批请假列表
     */
    @Operation(summary = "请假列表")
    @Login
    @PostMapping("list")
    public Result<IPage<LeaveVo>> list(@RequestBody @Validated LeavePageBo bo) {
        return Result.success(teacherLeaveService.list(bo));
    }

    /**
     * 审批请假申请
     */
    @Operation(summary = "请假审批")
    @Login
    @PostMapping("approve")
    public Result<Void> approve(@RequestBody @Validated LeaveApproveBo bo) {
        teacherLeaveService.approve(bo);
        return Result.success();
    }

    /**
     * 查询请假详情
     */
    @Operation(summary = "请假详情")
    @Login
    @PostMapping("detail")
    public Result<LeaveVo> detail(@RequestBody @Validated LeaveInfoBo bo) {
        return Result.success(teacherLeaveService.detail(bo.getLeaveId()));
    }
}
