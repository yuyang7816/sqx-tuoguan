package com.sqx.app.hosting.admin.compat.controller;

import com.sqx.app.hosting.admin.compat.domain.vo.AdminCompatPageVo;
import com.sqx.app.hosting.admin.compat.service.AdminHostingCompatService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 管理端钱包明细兼容接口，对接老版 Details/* 路径。
 */
@Tag(name = "管理端兼容-钱包明细", description = "legacy Details API")
@RestController
@RequestMapping("Details")
public class AdminDetailsCompatController {

    @Resource
    private AdminHostingCompatService adminHostingCompatService;

    /**
     * 用户钱包明细分页
     */
    @Operation(summary = "余额明细")
    @ApiResponse(content = @Content(schema = @Schema(implementation = AdminCompatPageVo.class)))
    @GetMapping("balanceDetailed")
    public Result<AdminCompatPageVo> balanceDetailed(@RequestParam Long userId,
                                                     @RequestParam(required = false) Long page,
                                                     @RequestParam(required = false) Long limit) {
        return Result.success(adminHostingCompatService.balanceDetailed(userId, page, limit));
    }
}
