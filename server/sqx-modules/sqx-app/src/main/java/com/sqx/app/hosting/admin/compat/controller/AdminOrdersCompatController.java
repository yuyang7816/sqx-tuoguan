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
 * 管理端订单兼容接口，对接老版 orders/* 路径。
 */
@Tag(name = "管理端兼容-订单", description = "legacy orders API")
@RestController
@RequestMapping("orders")
public class AdminOrdersCompatController {

    @Resource
    private AdminHostingCompatService adminHostingCompatService;

    /**
     * 用户订单分页
     */
    @Operation(summary = "订单列表")
    @ApiResponse(content = @Content(schema = @Schema(implementation = AdminCompatPageVo.class)))
    @GetMapping("selectOrdersList")
    public Result<AdminCompatPageVo> selectOrdersList(@RequestParam(required = false) Long userId,
                                                      @RequestParam(required = false) Long page,
                                                      @RequestParam(required = false) Long limit) {
        return Result.success(adminHostingCompatService.selectOrdersList(userId, page, limit));
    }
}
