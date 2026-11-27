package com.sqx.app.hosting.teacher.controller;

import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.bo.SwitchCampusBo;
import com.sqx.app.hosting.domain.bo.SwitchClassBo;
import com.sqx.app.hosting.domain.vo.TeacherGradeClassGroupVo;
import com.sqx.app.hosting.domain.vo.TeacherBindInfoVo;
import com.sqx.app.hosting.domain.vo.TeacherDashboardVo;
import com.sqx.app.hosting.teacher.service.TeacherHomeService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

/**
 * 教师端工作台接口，返回班级统计与待办摘要。
 */
@Tag(name = "托管-教师工作台", description = "教师端工作台")
@RestController
@RequestMapping(HostingConstant.HOSTING_TEACHER_PREFIX + "/home")
public class TeacherHomeController {

    @Resource
    private TeacherHomeService teacherHomeService;

    /**
     * 查询教师工作台数据
     */
    @Operation(summary = "工作台")
    @Login
    @GetMapping("dashboard")
    public Result<TeacherDashboardVo> dashboard() {
        return Result.success(teacherHomeService.dashboard());
    }

    /**
     * 查询教师绑定信息
     */
    @Operation(summary = "绑定信息")
    @Login
    @GetMapping("bindInfo")
    public Result<TeacherBindInfoVo> bindInfo() {
        return Result.success(teacherHomeService.bindInfo());
    }

    /**
     * 查询教师可切换的班级列表
     */
    @Operation(summary = "班级列表（按年级分组）")
    @Login
    @GetMapping("class/list")
    public Result<List<TeacherGradeClassGroupVo>> classList() {
        return Result.success(teacherHomeService.listClasses());
    }

    /**
     * 切换当前工作班级
     */
    @Operation(summary = "切换班级")
    @Login
    @PostMapping("switchClass")
    public Result<Void> switchClass(@RequestBody @Validated SwitchClassBo bo) {
        teacherHomeService.switchClass(bo);
        return Result.success();
    }

    /**
     * 切换当前工作校区
     */
    @Operation(summary = "切换校区")
    @Login
    @PostMapping("switchCampus")
    public Result<Void> switchCampus(@RequestBody @Validated SwitchCampusBo bo) {
        teacherHomeService.switchCampus(bo);
        return Result.success();
    }

    @Operation(summary = "消息推送设置")
    @Login
    @GetMapping("settings")
    public Result<com.sqx.app.hosting.domain.vo.HostingSettingsVo> settings() {
        return Result.success(teacherHomeService.settings());
    }

    @Operation(summary = "更新消息推送设置")
    @Login
    @PostMapping("settings/update")
    public Result<Void> updateSettings(@RequestBody @Validated com.sqx.app.hosting.domain.bo.HostingSettingsUpdateBo bo) {
        teacherHomeService.updateSettings(bo);
        return Result.success();
    }

    @Operation(summary = "分享邀请信息")
    @Login
    @GetMapping("shareInfo")
    public Result<com.sqx.app.hosting.domain.vo.TeacherShareInfoVo> shareInfo() {
        return Result.success(teacherHomeService.shareInfo());
    }
}
