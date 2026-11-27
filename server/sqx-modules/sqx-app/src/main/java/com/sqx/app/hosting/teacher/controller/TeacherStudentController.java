package com.sqx.app.hosting.teacher.controller;

import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.constants.HostingConstant;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.hosting.domain.bo.AssignPackageBo;
import com.sqx.app.hosting.domain.bo.TeacherStudentPageBo;
import com.sqx.app.hosting.domain.bo.GuardianDeleteBo;
import com.sqx.app.hosting.domain.bo.GuardianSaveBo;
import com.sqx.app.hosting.domain.bo.PackageInfoBo;
import com.sqx.app.hosting.domain.bo.StudentClassRemoveBo;
import com.sqx.app.hosting.domain.bo.StudentHealthUpdateBo;
import com.sqx.app.hosting.domain.bo.StudentInfoBo;
import com.sqx.app.hosting.domain.bo.TeacherStudentCreateBo;
import com.sqx.app.hosting.domain.bo.TeacherStudentUpdateBo;
import com.sqx.app.hosting.domain.vo.PackageDetailVo;
import com.sqx.app.hosting.domain.vo.StudentBriefVo;
import com.sqx.app.hosting.domain.vo.StudentContractVo;
import com.sqx.app.hosting.domain.vo.StudentDetailVo;
import com.sqx.app.hosting.domain.vo.TeacherStudentListVo;
import com.sqx.app.hosting.teacher.service.TeacherStudentService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

/**
 * 教师端学员档案接口，查询负责班级学员列表与详情。
 */
@Tag(name = "托管-教师学员", description = "教师端学员档案")
@RestController
@RequestMapping(HostingConstant.HOSTING_TEACHER_PREFIX + "/student")
public class TeacherStudentController {

    @Resource
    private TeacherStudentService teacherStudentService;

    /**
     * 查询当前班级学员列表（classId 可选，不传则使用教师当前选中班级）
     */
    @Operation(summary = "学员列表")
    @Login
    @RequestMapping(value = "list", method = {RequestMethod.GET, RequestMethod.POST})
    public Result<TeacherStudentListVo> list(@RequestParam(required = false) Long classId,
                                             @RequestParam(required = false) String keyword) {
        return Result.success(teacherStudentService.list(classId, keyword));
    }

    /**
     * 分页查询学员（选人场景：布置作业、关联错题等）
     */
    @Operation(summary = "学员选人列表")
    @Login
    @PostMapping("picker")
    public Result<IPage<StudentBriefVo>> picker(@RequestBody @Validated TeacherStudentPageBo bo) {
        return Result.success(teacherStudentService.picker(bo));
    }

    /**
     * 查询学员档案详情
     */
    @Operation(summary = "学员详情")
    @Login
    @PostMapping("detail")
    public Result<StudentDetailVo> detail(@RequestBody @Validated StudentInfoBo bo) {
        return Result.success(teacherStudentService.detail(bo));
    }

    /**
     * 教师添加学员（自动创建/关联家长账号）
     */
    @Operation(summary = "添加学员")
    @Login
    @PostMapping("create")
    public Result<Long> create(@RequestBody @Validated TeacherStudentCreateBo bo) {
        return Result.success(teacherStudentService.create(bo));
    }

    /**
     * 修改学员档案
     */
    @Operation(summary = "修改学员")
    @Login
    @PostMapping("update")
    public Result<Void> update(@RequestBody @Validated TeacherStudentUpdateBo bo) {
        teacherStudentService.update(bo);
        return Result.success();
    }

    /**
     * 将学员从班级中移出
     */
    @Operation(summary = "移出班级")
    @Login
    @PostMapping("class/remove")
    public Result<Void> removeFromClass(@RequestBody @Validated StudentClassRemoveBo bo) {
        teacherStudentService.removeFromClass(bo);
        return Result.success();
    }

    /**
     * 更新学员健康档案
     */
    @Operation(summary = "更新健康档案")
    @Login
    @PostMapping("health/update")
    public Result<Void> updateHealth(@RequestBody @Validated StudentHealthUpdateBo bo) {
        teacherStudentService.updateHealth(bo);
        return Result.success();
    }

    /**
     * 新增或修改接送人
     */
    @Operation(summary = "保存接送人")
    @Login
    @PostMapping("guardian/save")
    public Result<Long> saveGuardian(@RequestBody @Validated GuardianSaveBo bo) {
        return Result.success(teacherStudentService.saveGuardian(bo));
    }

    /**
     * 删除接送人
     */
    @Operation(summary = "删除接送人")
    @Login
    @PostMapping("guardian/delete")
    public Result<Void> deleteGuardian(@RequestBody @Validated GuardianDeleteBo bo) {
        teacherStudentService.deleteGuardian(bo);
        return Result.success();
    }

    /**
     * 为学员指定托管套餐并生成待支付账单
     */
    @Operation(summary = "指定托管套餐")
    @Login
    @PostMapping("contract/assign")
    public Result<StudentContractVo> assignPackage(@RequestBody @Validated AssignPackageBo bo) {
        return Result.success(teacherStudentService.assignPackage(bo));
    }

    /**
     * 查询学校可用套餐列表
     */
    @Operation(summary = "套餐列表")
    @Login
    @GetMapping("package/list")
    public Result<List<PackageDetailVo>> packageList(@RequestParam Long schoolId) {
        return Result.success(teacherStudentService.listPackages(schoolId));
    }

    /**
     * 查询套餐详情
     */
    @Operation(summary = "套餐详情")
    @Login
    @PostMapping("package/detail")
    public Result<PackageDetailVo> packageDetail(@RequestBody @Validated PackageInfoBo bo) {
        return Result.success(teacherStudentService.packageDetail(bo));
    }
}
