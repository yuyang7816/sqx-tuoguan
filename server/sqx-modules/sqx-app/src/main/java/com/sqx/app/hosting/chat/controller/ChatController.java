package com.sqx.app.hosting.chat.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.chat.service.ChatService;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.bo.ChatHistoryBo;
import com.sqx.app.hosting.domain.bo.ChatSendBo;
import com.sqx.app.hosting.domain.bo.ChatSessionPageBo;
import com.sqx.app.hosting.domain.vo.ChatMessageVo;
import com.sqx.app.hosting.domain.vo.ChatSessionVo;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 托管聊天接口，家长与教师双端共用。
 */
@Tag(name = "托管-聊天", description = "家校聊天")
@RestController
@RequestMapping(HostingConstant.HOSTING_CHAT_PREFIX)
public class ChatController {

    @Resource
    private ChatService chatService;

    /**
     * 分页查询当前用户会话列表
     */
    @Operation(summary = "会话列表")
    @Login
    @PostMapping("session/page")
    public Result<IPage<ChatSessionVo>> sessionPage(@RequestBody @Validated ChatSessionPageBo bo) {
        return Result.success(chatService.sessionPage(bo));
    }

    /**
     * 分页查询当前用户会话列表（GET 兼容，建议改用 POST）
     */
    @Operation(summary = "会话列表(GET)")
    @Login
    @GetMapping("session/list")
    public Result<IPage<ChatSessionVo>> sessionList(@RequestParam Integer roleType,
                                                      @RequestParam(required = false) String keyword,
                                                      @RequestParam(required = false) Long page,
                                                      @RequestParam(required = false) Long limit) {
        ChatSessionPageBo bo = new ChatSessionPageBo();
        bo.setRoleType(roleType);
        bo.setKeyword(keyword);
        bo.setPage(page);
        bo.setLimit(limit);
        return Result.success(chatService.sessionPage(bo));
    }

    /**
     * 发送聊天消息
     */
    @Operation(summary = "发送消息")
    @Login
    @PostMapping("message/send")
    public Result<ChatMessageVo> send(@RequestBody @Validated ChatSendBo bo, @RequestParam Integer roleType) {
        return Result.success(chatService.send(bo, roleType));
    }

    /**
     * 分页查询历史消息
     */
    @Operation(summary = "历史消息")
    @Login
    @PostMapping("message/history")
    public Result<IPage<ChatMessageVo>> history(@RequestBody @Validated ChatHistoryBo bo, @RequestParam Integer roleType) {
        return Result.success(chatService.history(bo, roleType));
    }

    /**
     * 查询未读消息总数
     */
    @Operation(summary = "未读总数")
    @Login
    @GetMapping("unread/count")
    public Result<Integer> unreadCount(@RequestParam Integer roleType) {
        return Result.success(chatService.unreadCount(roleType));
    }
}
