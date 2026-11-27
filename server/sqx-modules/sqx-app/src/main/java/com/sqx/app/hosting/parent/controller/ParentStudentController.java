package com.sqx.app.hosting.parent.controller;

import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.bo.PackageInfoBo;
import com.sqx.app.hosting.domain.bo.ParentBindChildBo;
import com.sqx.app.hosting.domain.bo.ParentStudentUpdateBo;
import com.sqx.app.hosting.domain.bo.StudentInfoBo;
import com.sqx.app.hosting.domain.vo.PackageDetailVo;
import com.sqx.app.hosting.domain.vo.SchoolDetailVo;
import com.sqx.app.hosting.domain.vo.StudentBriefVo;
import com.sqx.app.hosting.domain.vo.StudentDetailVo;
import com.sqx.app.hosting.parent.service.ParentStudentService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

/**
 * 家长端孩子档案接口，查询绑定学员列表与详情。
 */
@Tag(name = "托管-家长学员", description = "家长端学员档案")
@RestController
@RequestMapping(HostingConstant.HOSTING_PARENT_PREFIX + "/student")
public class ParentStudentController {

    @Resource
    private ParentStudentService parentStudentService;

    /**
     * 查询家长绑定的孩子列表
     */
    @Operation(summary = "孩子列表")
    @Login
    @RequestMapping(value = "list", method = {RequestMethod.GET, RequestMethod.POST})
    public Result<List<StudentBriefVo>> list() {
        return Result.success(parentStudentService.list());
    }

    /**
     * 查询孩子档案详情
     */
    @Operation(summary = "孩子详情")
    @Login
    @PostMapping("detail")
    public Result<StudentDetailVo> detail(@RequestBody @Validated StudentInfoBo bo) {
        return Result.success(parentStudentService.detail(bo));
    }

    /**
     * 查询孩子所在学校（含经纬度，供导航）
     */
    @Operation(summary = "孩子所在学校")
    @Login
    @PostMapping("school")
    public Result<SchoolDetailVo> school(@RequestBody @Validated StudentInfoBo bo) {
        return Result.success(parentStudentService.schoolOfStudent(bo));
    }

    /**
     * 家长绑定孩子并选择班级
     */
    @Operation(summary = "绑定孩子")
    @Login
    @PostMapping("bind")
    public Result<StudentDetailVo> bind(@RequestBody @Validated ParentBindChildBo bo) {
        return Result.success(parentStudentService.bindChild(bo));
    }

    /**
     * 家长更新孩子档案（头像等）
     */
    @Operation(summary = "更新孩子档案")
    @Login
    @PostMapping("update")
    public Result<StudentDetailVo> update(@RequestBody @Validated ParentStudentUpdateBo bo) {
        return Result.success(parentStudentService.updateChild(bo));
    }

    /**
     * 查询套餐详情
     */
    @Operation(summary = "套餐详情")
    @Login
    @PostMapping("package/detail")
    public Result<PackageDetailVo> packageDetail(@RequestBody @Validated PackageInfoBo bo) {
        return Result.success(parentStudentService.packageDetail(bo));
    }
}
