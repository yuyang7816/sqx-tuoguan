package com.sqx.app.hosting.admin.controller;

import com.sqx.app.hosting.admin.domain.bo.AdminCampusSaveBo;
import com.sqx.app.hosting.admin.domain.bo.AdminCampusScopeBo;
import com.sqx.app.hosting.admin.service.AdminHostingScopeService;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 管理端校区与运营管理员权限配置。
 */
@Tag(name = "管理端-校区权限", description = "运营管理员校区权限")
@RestController
@RequestMapping(HostingConstant.HOSTING_ADMIN_PREFIX + "/scope")
public class AdminHostingScopeController {

    @Resource
    private AdminHostingScopeService adminHostingScopeService;

    /**
     * 校区下拉列表
     */
    @Operation(summary = "校区列表")
    @GetMapping("campus/list")
    public Result<List<Map<String, Object>>> campusList(@RequestParam(required = false) Long institutionId) {
        return Result.success(adminHostingScopeService.listCampus(institutionId));
    }

    /**
     * 新增校区
     */
    @Operation(summary = "新增校区")
    @PostMapping("campus/create")
    public Result<Void> saveCampus(@RequestBody @Validated AdminCampusSaveBo bo) {
        adminHostingScopeService.saveCampus(bo);
        return Result.success();
    }

    /**
     * 更新校区
     */
    @Operation(summary = "更新校区")
    @PostMapping("campus/update")
    public Result<Void> updateCampus(@RequestBody @Validated AdminCampusSaveBo bo) {
        adminHostingScopeService.updateCampus(bo);
        return Result.success();
    }

    /**
     * 删除校区
     */
    @Operation(summary = "删除校区")
    @PostMapping("campus/delete")
    public Result<Void> deleteCampus(@RequestBody Map<String, Long> body) {
        adminHostingScopeService.deleteCampus(body.get("id"));
        return Result.success();
    }

    /**
     * 查询运营管理员校区权限
     */
    @Operation(summary = "查询管理员校区权限")
    @GetMapping("campus/get")
    public Result<List<Long>> getCampusScope(@RequestParam Long sysUserId) {
        return Result.success(adminHostingScopeService.getCampusScope(sysUserId));
    }

    /**
     * 保存运营管理员校区权限（仅总管理员可操作）
     */
    @Operation(summary = "保存管理员校区权限")
    @PostMapping("campus/save")
    public Result<Void> saveCampusScope(@RequestBody @Validated AdminCampusScopeBo bo) {
        adminHostingScopeService.saveCampusScope(bo);
        return Result.success();
    }
}
