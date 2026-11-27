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

/**
 * 管理端消息中心兼容接口，对接老版 message/* 路径。
 */
@Tag(name = "管理端兼容-消息", description = "legacy message API")
@RestController
@RequestMapping("message")
public class AdminMessageCompatController {

    @Resource
    private AdminHostingCompatService adminHostingCompatService;

    /**
     * 按类型分页查询消息
     */
    @Operation(summary = "消息分页")
    @ApiResponse(content = @Content(schema = @Schema(implementation = AdminCompatPageVo.class)))
    @GetMapping("selectMessageByType")
    public Result<AdminCompatPageVo> selectMessageByType(@RequestParam(required = false) Long page,
                                                         @RequestParam(required = false) Long limit,
                                                         @RequestParam(required = false) Integer state,
                                                         @RequestParam(required = false) String platform,
                                                         @RequestParam(required = false) Integer status) {
        return Result.success(adminHostingCompatService.selectMessageByType(page, limit, state, platform, status));
    }

    /**
     * 按用户分页查询消息
     */
    @Operation(summary = "用户消息分页")
    @GetMapping("selectMessageByUserId")
    public Result<AdminCompatPageVo> selectMessageByUserId(@RequestParam Long userId,
                                                           @RequestParam(required = false) Long page,
                                                           @RequestParam(required = false) Long limit,
                                                           @RequestParam(required = false) Integer state) {
        return Result.success(adminHostingCompatService.selectMessageByUserId(userId, page, limit, state));
    }

    /**
     * 审核用户消息/注销申请
     */
    @Operation(summary = "审核消息")
    @PostMapping("auditMessage")
    public Result<Void> auditMessage(@RequestParam Long messageId,
                                     @RequestParam(required = false) Integer status,
                                     @RequestParam(required = false) String auditContent,
                                     @RequestParam(required = false) Integer state) {
        adminHostingCompatService.auditMessage(messageId, status, auditContent, state);
        return Result.success();
    }
}
