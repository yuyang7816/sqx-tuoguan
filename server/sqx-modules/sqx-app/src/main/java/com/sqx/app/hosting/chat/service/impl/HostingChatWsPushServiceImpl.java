package com.sqx.app.hosting.chat.service.impl;

import com.alibaba.fastjson2.JSON;
import com.sqx.app.hosting.chat.constants.HostingChatWsConstants;
import com.sqx.app.hosting.chat.domain.vo.HostingChatWsMessageVo;
import com.sqx.app.hosting.chat.service.HostingChatWsPushService;
import com.sqx.app.hosting.domain.entity.MessageRecord;
import com.sqx.app.hosting.domain.entity.MessageSession;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.common.websocket.utils.WebSocketUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 家校聊天 WebSocket 推送实现。
 */
@Slf4j
@Service
public class HostingChatWsPushServiceImpl implements HostingChatWsPushService {

    @Override
    public void pushChatMessage(MessageSession session, MessageRecord record, Integer senderRole) {
        if (session == null || record == null) {
            return;
        }
        Long targetUserId = HostingRoleType.PARENT.getCode().equals(senderRole)
                ? session.getTeacherUserId()
                : session.getParentUserId();
        if (targetUserId == null) {
            return;
        }

        HostingChatWsMessageVo payload = new HostingChatWsMessageVo();
        payload.setBizType(HostingChatWsConstants.BIZ_TYPE);
        payload.setSessionId(session.getId());
        payload.setId(record.getId());
        payload.setSenderRole(record.getSenderRole());
        payload.setMsgType(record.getMsgType());
        payload.setContent(record.getContent());
        payload.setFileUrl(record.getFileUrl());
        payload.setStudentId(session.getStudentId());
        payload.setCreateTime(record.getCreateTime());

        try {
            WebSocketUtils.sendMessage(targetUserId, JSON.toJSONString(payload));
        } catch (Exception ex) {
            log.warn("[hosting-chat-ws] 推送失败 sessionId={}, targetUserId={}", session.getId(), targetUserId, ex);
        }
    }
}
