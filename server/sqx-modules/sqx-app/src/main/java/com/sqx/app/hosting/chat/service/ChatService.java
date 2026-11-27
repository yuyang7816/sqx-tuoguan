package com.sqx.app.hosting.chat.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.hosting.domain.bo.ChatHistoryBo;
import com.sqx.app.hosting.domain.bo.ChatSendBo;
import com.sqx.app.hosting.domain.bo.ChatSessionPageBo;
import com.sqx.app.hosting.domain.vo.ChatMessageVo;
import com.sqx.app.hosting.domain.vo.ChatSessionVo;

/**
 * Chat Service 服务接口。
 */
public interface ChatService {

    IPage<ChatSessionVo> sessionPage(ChatSessionPageBo bo);

    ChatMessageVo send(ChatSendBo bo, Integer roleType);

    IPage<ChatMessageVo> history(ChatHistoryBo bo, Integer roleType);

    int unreadCount(Integer roleType);
}
