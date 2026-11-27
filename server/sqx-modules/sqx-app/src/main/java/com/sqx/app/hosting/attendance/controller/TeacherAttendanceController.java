package com.sqx.app.hosting.attendance.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.attendance.service.TeacherAttendanceService;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.bo.*;
import com.sqx.app.hosting.domain.vo.AttendanceVo;
import com.sqx.app.hosting.domain.vo.TeacherAttendanceListVo;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 教师端考勤管理接口，支持签到、批量签到与明细查询。
 */
@Tag(name = "托管-教师考勤", description = "教师端考勤管理")
@RestController
@RequestMapping(HostingConstant.HOSTING_TEACHER_PREFIX + "/attendance")
public class TeacherAttendanceController {

    @Resource
    private TeacherAttendanceService teacherAttendanceService;

    /**
     * 班级学员考勤总览（含统计与在托状态）
     */
    @Operation(summary = "班级考勤总览")
    @Login
    @PostMapping("classList")
    public Result<TeacherAttendanceListVo> classList(@RequestBody @Validated ClassDatePageBo bo) {
        return Result.success(teacherAttendanceService.classList(bo));
    }

    /**
     * 分页查询班级考勤列表
     */
    @Operation(summary = "考勤列表")
    @Login
    @PostMapping("list")
    public Result<IPage<AttendanceVo>> list(@RequestBody @Validated ClassDatePageBo bo) {
        return Result.success(teacherAttendanceService.list(bo));
    }

    /**
     * 学生单人签到
     */
    @Operation(summary = "学生签到")
    @Login
    @PostMapping("sign")
    public Result<Void> sign(@RequestBody @Validated AttendanceSignBo bo) {
        teacherAttendanceService.sign(bo);
        return Result.success();
    }

    /**
     * 全班批量签到
     */
    @Operation(summary = "批量签到")
    @Login
    @PostMapping("batchSign")
    public Result<Void> batchSign(@RequestBody @Validated AttendanceBatchSignBo bo) {
        teacherAttendanceService.batchSign(bo);
        return Result.success();
    }

    /**
     * 查询学生考勤详情
     */
    @Operation(summary = "考勤详情")
    @Login
    @PostMapping("detail")
    public Result<AttendanceVo> detail(@RequestBody @Validated AttendanceDetailBo bo) {
        return Result.success(teacherAttendanceService.detail(bo));
    }

    /**
     * 教师登记请假
     */
    @Operation(summary = "教师登记请假")
    @Login
    @PostMapping("registerLeave")
    public Result<Void> registerLeave(@RequestBody @Validated TeacherRegisterLeaveBo bo) {
        teacherAttendanceService.registerLeave(bo);
        return Result.success();
    }

    /**
     * 考勤详情保存/补签
     */
    @Operation(summary = "考勤保存")
    @Login
    @PostMapping("save")
    public Result<Void> save(@RequestBody @Validated AttendanceSaveBo bo) {
        teacherAttendanceService.save(bo);
        return Result.success();
    }
}
