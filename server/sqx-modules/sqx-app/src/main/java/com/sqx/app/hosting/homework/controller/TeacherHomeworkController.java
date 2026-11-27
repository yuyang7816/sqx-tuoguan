package com.sqx.app.hosting.homework.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.bo.*;
import com.sqx.app.hosting.domain.vo.HomeworkDetailVo;
import com.sqx.app.hosting.domain.vo.HomeworkMetaVo;
import com.sqx.app.hosting.domain.vo.HomeworkSubmissionVo;
import com.sqx.app.hosting.domain.vo.HomeworkVo;
import com.sqx.app.hosting.homework.service.TeacherHomeworkService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 教师端作业管理接口，支持创建、查询、批改作业。
 */
@Tag(name = "托管-教师作业", description = "教师端作业管理")
@RestController
@RequestMapping(HostingConstant.HOSTING_TEACHER_PREFIX + "/homework")
public class TeacherHomeworkController {

    @Resource
    private TeacherHomeworkService teacherHomeworkService;

    /**
     * 创建班级作业
     */
    @Operation(summary = "创建作业")
    @Login
    @PostMapping("create")
    public Result<Void> create(@RequestBody @Validated HomeworkCreateBo bo) {
        teacherHomeworkService.create(bo);
        return Result.success();
    }

    /**
     * 编辑作业
     */
    @Operation(summary = "编辑作业")
    @Login
    @PostMapping("update")
    public Result<Void> update(@RequestBody @Validated HomeworkUpdateBo bo) {
        teacherHomeworkService.update(bo);
        return Result.success();
    }

    /**
     * 发布草稿作业
     */
    @Operation(summary = "发布作业")
    @Login
    @PostMapping("publish")
    public Result<Void> publish(@RequestBody @Validated HomeworkInfoBo bo) {
        teacherHomeworkService.publish(bo.getHomeworkId());
        return Result.success();
    }

    /**
     * 删除作业
     */
    @Operation(summary = "删除作业")
    @Login
    @PostMapping("delete")
    public Result<Void> delete(@RequestBody @Validated HomeworkInfoBo bo) {
        teacherHomeworkService.delete(bo.getHomeworkId());
        return Result.success();
    }

    /**
     * 分页查询作业列表
     */
    @Operation(summary = "作业列表")
    @Login
    @PostMapping("list")
    public Result<IPage<HomeworkVo>> list(@RequestBody @Validated HomeworkPageBo bo) {
        return Result.success(teacherHomeworkService.list(bo));
    }

    /**
     * 查询作业详情及提交进度
     */
    @Operation(summary = "作业详情")
    @Login
    @PostMapping("detail")
    public Result<HomeworkDetailVo> detail(@RequestBody @Validated HomeworkInfoBo bo) {
        return Result.success(teacherHomeworkService.detail(bo));
    }

    /**
     * 查询作业基础信息（编辑用）
     */
    @Operation(summary = "作业基础信息")
    @Login
    @PostMapping("meta")
    public Result<HomeworkMetaVo> meta(@RequestBody @Validated HomeworkInfoBo bo) {
        return Result.success(teacherHomeworkService.meta(bo.getHomeworkId()));
    }

    /**
     * 查询作业学生提交列表
     */
    @Operation(summary = "作业提交列表")
    @Login
    @PostMapping("submission/list")
    public Result<IPage<HomeworkSubmissionVo>> submissionList(@RequestBody @Validated HomeworkSubmissionListBo bo) {
        return Result.success(teacherHomeworkService.listSubmissions(bo));
    }

    /**
     * 批改学生作业提交
     */
    @Operation(summary = "批改作业")
    @Login
    @PostMapping("review")
    public Result<Void> review(@RequestBody @Validated HomeworkReviewBo bo) {
        teacherHomeworkService.review(bo);
        return Result.success();
    }
}
