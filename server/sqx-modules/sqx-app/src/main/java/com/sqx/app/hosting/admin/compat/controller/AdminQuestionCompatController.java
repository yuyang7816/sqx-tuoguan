package com.sqx.app.hosting.admin.compat.controller;

import com.sqx.app.hosting.admin.compat.domain.vo.AdminCompatPageVo;
import com.sqx.app.hosting.admin.compat.service.AdminHostingCompatService;
import com.sqx.app.hosting.domain.bo.AdminChatSaveBo;
import com.sqx.app.hosting.domain.bo.AdminChatUpdateBo;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;

/**
 * 管理端 AI 问答/聊天记录兼容接口，对接老版 admin/question/* 路径。
 */
@Tag(name = "管理端兼容-AI问答", description = "legacy admin/question API")
@RestController
@RequestMapping("admin/question")
public class AdminQuestionCompatController {

    @Resource
    private AdminHostingCompatService adminHostingCompatService;

    /**
     * 用户 AI 问答/聊天记录分页
     */
    @Operation(summary = "聊天记录")
    @ApiResponse(content = @Content(schema = @Schema(implementation = AdminCompatPageVo.class)))
    @GetMapping("getChatList")
    public Result<AdminCompatPageVo> getChatList(@RequestParam Long userId,
                                                 @RequestParam(required = false) Long page,
                                                 @RequestParam(required = false) Long limit) {
        return Result.success(adminHostingCompatService.getChatList(userId, page, limit));
    }

    /**
     * 删除聊天记录
     */
    @Operation(summary = "删除聊天记录")
    @PostMapping("deleteChat")
    public Result<Void> deleteChat(@RequestParam Long chatId) {
        adminHostingCompatService.deleteChat(chatId);
        return Result.success();
    }

    /**
     * 新增聊天记录
     */
    @Operation(summary = "新增聊天记录")
    @PostMapping("saveChat")
    public Result<Void> saveChat(@RequestBody @Valid AdminChatSaveBo bo) {
        adminHostingCompatService.saveChat(bo.getUserId(), bo.getPrompt(), bo.getAnswer());
        return Result.success();
    }

    /**
     * 修改聊天记录
     */
    @Operation(summary = "修改聊天记录")
    @PostMapping("updateChat")
    public Result<Void> updateChat(@RequestBody @Valid AdminChatUpdateBo bo) {
        adminHostingCompatService.updateChat(bo.getChatId(), bo.getPrompt(), bo.getAnswer());
        return Result.success();
    }
}
