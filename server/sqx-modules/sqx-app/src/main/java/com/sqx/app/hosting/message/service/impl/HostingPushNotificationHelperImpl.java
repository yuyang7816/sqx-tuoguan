package com.sqx.app.hosting.message.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.sqx.app.base.notification.core.enums.NotificationChannel;
import com.sqx.app.base.notification.core.model.NotificationRequest;
import com.sqx.app.base.notification.core.service.INotificationService;
import com.sqx.app.base.user.db.service.IUserService;
import com.sqx.app.base.user.domain.entity.UserEntity;
import com.sqx.app.hosting.db.service.ITeacherProfileService;
import com.sqx.app.hosting.domain.entity.TeacherProfile;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.app.hosting.message.service.HostingPushNotificationHelper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;
import java.util.UUID;

/**
 * 托管消息推送：站内信、微信小程序、个推 APP。
 */
@Slf4j
@Service
public class HostingPushNotificationHelperImpl implements HostingPushNotificationHelper {

    @Resource
    private INotificationService notificationService;
    @Resource
    private IUserService userService;
    @Resource
    private ITeacherProfileService teacherProfileService;

    @Override
    public void push(Long userId, Integer roleType, String title, String content, String jumpUrl, Long dataId) {
        if (userId == null) {
            return;
        }
        if (HostingRoleType.TEACHER.getCode().equals(roleType) && !teacherPushEnabled(userId)) {
            return;
        }
        UserEntity user = userService.getById(userId);
        if (user == null) {
            return;
        }
        NotificationRequest request = new NotificationRequest();
        request.setUserId(userId);
        request.setTitle(StringUtils.defaultIfBlank(title, "托管通知"));
        request.setContent(StringUtils.defaultIfBlank(content, ""));
        request.setUrl(jumpUrl);
        request.setDataId(dataId);
        request.setType(3);
        request.setMsgNo(UUID.randomUUID().toString().replace("-", ""));
        request.setCid(user.getCid());
        request.setClientType(HostingRoleType.TEACHER.getCode().equals(roleType) ? "teacher" : "parent");
        try {
            notificationService.send(request,
                    NotificationChannel.INSTATION.code(),
                    NotificationChannel.MA.code(),
                    NotificationChannel.APP.code());
        } catch (Exception ex) {
            log.warn("[hosting-push] 推送失败 userId={}, title={}", userId, title, ex);
        }
    }

    private boolean teacherPushEnabled(Long userId) {
        QueryWrapper<TeacherProfile> qw = new QueryWrapper<>();
        qw.lambda().eq(TeacherProfile::getUserId, userId).last("limit 1");
        TeacherProfile profile = teacherProfileService.getOne(qw);
        if (profile == null) {
            return true;
        }
        if (Objects.equals(profile.getSilentMode(), 1)) {
            return false;
        }
        return !Objects.equals(profile.getPushEnabled(), 0);
    }
}
