package com.sqx.app.hosting.message.service;

/**
 * 托管业务多渠道消息推送。
 */
public interface HostingPushNotificationHelper {

    void push(Long userId, Integer roleType, String title, String content, String jumpUrl, Long dataId);
}
