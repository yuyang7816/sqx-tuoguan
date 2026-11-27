package com.sqx.app.hosting.admin.compat.controller;

import com.sqx.app.hosting.admin.compat.domain.vo.AdminCompatPageVo;
import com.sqx.app.hosting.admin.compat.service.AdminHostingCompatService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 管理端会员等级兼容接口，对接老版 vip/* 路径。
 */
@Tag(name = "管理端兼容-会员等级", description = "legacy vip API")
@RestController
@RequestMapping("vip")
public class AdminVipCompatController {

    @Resource
    private AdminHostingCompatService adminHostingCompatService;

    /**
     * 会员等级选项列表
     */
    @Operation(summary = "会员等级列表")
    @GetMapping("selectVipList")
    public Result<AdminCompatPageVo> selectVipList(@RequestParam(required = false) Long page,
                                                   @RequestParam(required = false) Long limit,
                                                   @RequestParam(required = false) String vipName,
                                                   @RequestParam(required = false) Integer isEnable) {
        return Result.success(adminHostingCompatService.selectVipList(page, limit, vipName, isEnable));
    }
}
