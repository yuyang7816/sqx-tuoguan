package com.sqx.app.hosting.admin.compat.controller;

import com.sqx.app.hosting.admin.compat.domain.vo.AdminCompatPageVo;
import com.sqx.app.hosting.admin.compat.service.AdminHostingCompatService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 管理端首页装修兼容接口，对接老版 banner/* 路径。
 */
@Tag(name = "管理端兼容-Banner", description = "legacy banner API")
@RestController
@RequestMapping("banner")
public class AdminBannerCompatController {

    @Resource
    private AdminHostingCompatService adminHostingCompatService;

    /**
     * 分页查询 Banner
     */
    @Operation(summary = "Banner分页")
    @ApiResponse(content = @Content(schema = @Schema(implementation = AdminCompatPageVo.class)))
    @GetMapping("selectBannerPage")
    public Result<AdminCompatPageVo> selectBannerPage(@RequestParam(required = false) Long page,
                                                      @RequestParam(required = false) Long limit,
                                                      @RequestParam(required = false) Integer state,
                                                      @RequestParam(required = false) Integer classify) {
        return Result.success(adminHostingCompatService.selectBannerPage(page, limit, state, classify));
    }

    /**
     * 新增 Banner
     */
    @Operation(summary = "新增Banner")
    @PostMapping("insertBanner")
    public Result<Void> insertBanner(@RequestBody Map<String, Object> data) {
        adminHostingCompatService.insertBanner(data);
        return Result.success();
    }

    /**
     * 更新 Banner
     */
    @Operation(summary = "更新Banner")
    @PostMapping("updateBannerById")
    public Result<Void> updateBannerById(@RequestBody Map<String, Object> data) {
        adminHostingCompatService.updateBannerById(data);
        return Result.success();
    }

    /**
     * 删除 Banner
     */
    @Operation(summary = "删除Banner")
    @GetMapping("deleteBannerById")
    public Result<Void> deleteBannerById(@RequestParam String ids) {
        adminHostingCompatService.deleteBannerById(ids);
        return Result.success();
    }

    /**
     * 切换 Banner 状态
     */
    @Operation(summary = "切换Banner状态")
    @PostMapping("updateBannerStateById")
    public Result<Void> updateBannerStateById(@RequestParam Long id) {
        adminHostingCompatService.updateBannerStateById(id);
        return Result.success();
    }
}
