package com.sqx.app.hosting.message.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.hosting.domain.bo.MessagePageBo;
import com.sqx.app.hosting.domain.vo.HostingMessageVo;



/**
 * Hosting Notification Service 服务接口。
 */
public interface HostingNotificationService {

    IPage<HostingMessageVo> page(MessagePageBo bo, Integer roleType);

    void markRead(Long messageId, Integer roleType);

    void markAllRead(Integer roleType);

    int unreadCount(Integer roleType);

    /**
     * 聊天离线通知：同会话站内信 upsert，并走小程序/个推（由调用方判断在线状态）。
     */
    void notifyChatOffline(Long userId, Long studentId, Integer roleType, String preview,
                           Long sessionId, String jumpUrl);

    void send(Long userId, Integer roleType, String msgType, String title, String content,
               String bizType, Long bizId, String jumpUrl);

    void send(Long userId, Long studentId, Integer roleType, String msgType, String title, String content,
              String bizType, Long bizId, String jumpUrl);

    void notifyTeachersByStudent(Long studentId, String msgType, String title, String content,
                                 String bizType, Long bizId, String jumpUrl);

    com.sqx.app.hosting.domain.vo.HostingMessageBriefVo latestByStudent(Long userId, Integer roleType, Long studentId);

    com.sqx.app.hosting.domain.vo.HostingMessageBriefVo latest(Long userId, Integer roleType);
}
