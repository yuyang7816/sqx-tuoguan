package com.sqx.app.hosting.admin.compat.controller;

import com.sqx.app.hosting.admin.compat.domain.vo.AdminCompatPageVo;
import com.sqx.app.hosting.admin.compat.service.AdminHostingCompatService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 管理端用户会员值兼容接口，对接老版 userVipDetails/* 路径。
 */
@Tag(name = "管理端兼容-会员值", description = "legacy userVipDetails API")
@RestController
@RequestMapping("userVipDetails")
public class AdminUserVipDetailsCompatController {

    @Resource
    private AdminHostingCompatService adminHostingCompatService;

    /**
     * 用户会员值汇总
     */
    @Operation(summary = "会员值汇总")
    @GetMapping("selectUserVipDetailsByUserId")
    public Result<Map<String, Object>> selectUserVipDetailsByUserId(@RequestParam Long userId) {
        return Result.success(adminHostingCompatService.selectUserVipDetailsByUserId(userId));
    }

    /**
     * 用户会员值明细分页
     */
    @Operation(summary = "会员值明细")
    @GetMapping("selectUserVipDetailsList")
    public Result<AdminCompatPageVo> selectUserVipDetailsList(@RequestParam Long userId,
                                                                @RequestParam(required = false) Long page,
                                                                @RequestParam(required = false) Long limit) {
        return Result.success(adminHostingCompatService.selectUserVipDetailsList(userId, page, limit));
    }

    /**
     * 新增用户会员值
     */
    @Operation(summary = "新增会员值")
    @PostMapping("insertUserVipDetails")
    public Result<Void> insertUserVipDetails(@RequestBody Map<String, Object> data) {
        adminHostingCompatService.insertUserVipDetails(data);
        return Result.success();
    }

    /**
     * 删除用户会员值
     */
    @Operation(summary = "删除会员值")
    @PostMapping("deleteUserVipDetails")
    public Result<Void> deleteUserVipDetails(@RequestParam Long userVipDetailsId) {
        adminHostingCompatService.deleteUserVipDetails(userVipDetailsId);
        return Result.success();
    }
}
