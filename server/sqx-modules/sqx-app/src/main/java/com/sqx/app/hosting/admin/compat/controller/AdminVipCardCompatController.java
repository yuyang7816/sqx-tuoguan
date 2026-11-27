package com.sqx.app.hosting.admin.compat.controller;

import com.sqx.app.hosting.admin.compat.domain.vo.AdminCompatPageVo;
import com.sqx.app.hosting.admin.compat.service.AdminHostingCompatService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 管理端周期卡兼容接口，对接老版 vipCard/* 路径。
 */
@Tag(name = "管理端兼容-周期卡", description = "legacy vipCard API")
@RestController
@RequestMapping("vipCard")
public class AdminVipCardCompatController {

    @Resource
    private AdminHostingCompatService adminHostingCompatService;

    /**
     * 周期卡选项列表
     */
    @Operation(summary = "周期卡列表")
    @GetMapping("selectVipCardList")
    public Result<AdminCompatPageVo> selectVipCardList(@RequestParam(required = false) Long page,
                                                       @RequestParam(required = false) Long limit) {
        return Result.success(adminHostingCompatService.selectVipCardList(page, limit));
    }

    /**
     * 设置用户周期卡
     */
    @Operation(summary = "设置用户周期卡")
    @PostMapping("setUserVipCard")
    public Result<Void> setUserVipCard(@RequestParam Long userId, @RequestParam Long vipCardId) {
        adminHostingCompatService.setUserVipCard(userId, vipCardId);
        return Result.success();
    }
}
