package com.sqx.app.hosting.chat.service;

import com.sqx.app.hosting.domain.entity.MessageRecord;
import com.sqx.app.hosting.domain.entity.MessageSession;

/**
 * 家校聊天 WebSocket 推送服务。
 */
public interface HostingChatWsPushService {

    /**
     * 向会话对方推送实时聊天消息。
     *
     * @param session    会话
     * @param record     消息记录
     * @param senderRole 发送方角色
     */
    void pushChatMessage(MessageSession session, MessageRecord record, Integer senderRole);
}
