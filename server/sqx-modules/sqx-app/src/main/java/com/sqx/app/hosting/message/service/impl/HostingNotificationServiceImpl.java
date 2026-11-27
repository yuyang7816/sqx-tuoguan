package com.sqx.app.hosting.message.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.bo.MessagePageBo;
import com.sqx.app.hosting.domain.entity.HostingMessageNotification;
import com.sqx.app.hosting.domain.entity.StudentProfile;
import com.sqx.app.hosting.domain.entity.TeacherClassRelation;
import com.sqx.app.hosting.domain.vo.HostingMessageBriefVo;
import com.sqx.app.hosting.domain.vo.HostingMessageVo;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.app.hosting.enums.MessageType;
import com.sqx.app.hosting.message.service.HostingNotificationService;
import com.sqx.app.hosting.message.service.HostingPushNotificationHelper;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.mybatis.utils.PageUtil;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;



/**
 * Hosting Notification Service 服务实现。
 */
@Service
public class HostingNotificationServiceImpl implements HostingNotificationService {

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private IHostingMessageNotificationService iHostingMessageNotificationService;
    @Resource
    private IStudentProfileService iStudentProfileService;
    @Resource
    private ITeacherClassRelationService iTeacherClassRelationService;
    @Resource
    private HostingPushNotificationHelper hostingPushNotificationHelper;

        /**
     * 分页查询，按 eduKey 路由子模块
     */
public IPage<HostingMessageVo> page(MessagePageBo bo, Integer roleType) {
        Long userId = hostingContextHelper.getCurrentUserId();
        Page<HostingMessageNotification> page = PageUtil.initPage(bo.getPage(), bo.getLimit());
        QueryWrapper<HostingMessageNotification> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(HostingMessageNotification::getUserId, userId)
                .eq(HostingMessageNotification::getRoleType, roleType)
                .eq(StringUtils.isNotBlank(bo.getMsgType()), HostingMessageNotification::getMsgType, bo.getMsgType())
                .eq(Objects.nonNull(bo.getIsRead()), HostingMessageNotification::getIsRead, bo.getIsRead())
                // 聊天归聊天 Tab，消息中心不展示
                .ne(HostingMessageNotification::getBizType, MessageType.CHAT.getCode())
                .orderByDesc(HostingMessageNotification::getCreateTime);
        IPage<HostingMessageNotification> iPage = iHostingMessageNotificationService.page(page, qw);
        List<HostingMessageVo> voList = iPage.getRecords().stream().map(r -> {
            HostingMessageVo vo = new HostingMessageVo();
            BeanUtils.copyProperties(r, vo);
            return vo;
        }).collect(Collectors.toList());
        fillStudentNames(voList);
        return PageUtil.copyPage(iPage, voList);
    }

        /**
     * mark Read
     */
public void markRead(Long messageId, Integer roleType) {
        Long userId = hostingContextHelper.getCurrentUserId();
        HostingMessageNotification msg = iHostingMessageNotificationService.getById(messageId);
        if (Objects.isNull(msg) || !Objects.equals(msg.getUserId(), userId)) {
            throw new BizException(HostingError.INFO_NOT_FOUND);
        }
        msg.setIsRead(1);
        iHostingMessageNotificationService.updateById(msg);
    }

        /**
     * mark All Read
     */
public void markAllRead(Integer roleType) {
        Long userId = hostingContextHelper.getCurrentUserId();
        UpdateWrapper<HostingMessageNotification> uw = new UpdateWrapper<>();
        uw.lambda()
                .eq(HostingMessageNotification::getUserId, userId)
                .eq(HostingMessageNotification::getRoleType, roleType)
                .eq(HostingMessageNotification::getIsRead, 0)
                .set(HostingMessageNotification::getIsRead, 1);
        iHostingMessageNotificationService.update(new HostingMessageNotification(), uw);
    }

        /**
     * unread Count
     */
public int unreadCount(Integer roleType) {
        Long userId = hostingContextHelper.getCurrentUserId();
        QueryWrapper<HostingMessageNotification> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(HostingMessageNotification::getUserId, userId)
                .eq(HostingMessageNotification::getRoleType, roleType)
                .eq(HostingMessageNotification::getIsRead, 0)
                // 聊天未读由会话表承接，不计入系统消息角标
                .ne(HostingMessageNotification::getBizType, MessageType.CHAT.getCode());
        return (int) iHostingMessageNotificationService.count(qw);
    }

    @Override
    public void notifyChatOffline(Long userId, Long studentId, Integer roleType, String preview,
                                  Long sessionId, String jumpUrl) {
        if (userId == null || sessionId == null) {
            return;
        }
        String title = "新聊天消息";
        String studentName = resolveStudentName(studentId);
        String resolvedTitle = applyStudentNameToTitle(studentName, title, preview);
        String resolvedContent = applyStudentNameToContent(studentName, StringUtils.defaultIfBlank(preview, "您有一条新消息"));
        QueryWrapper<HostingMessageNotification> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(HostingMessageNotification::getUserId, userId)
                .eq(HostingMessageNotification::getRoleType, roleType)
                .eq(HostingMessageNotification::getBizType, MessageType.CHAT.getCode())
                .eq(HostingMessageNotification::getBizId, sessionId)
                .last("limit 1");
        HostingMessageNotification existing = iHostingMessageNotificationService.getOne(qw);
        if (existing != null) {
            existing.setStudentId(studentId);
            existing.setTitle(resolvedTitle);
            existing.setContent(resolvedContent);
            existing.setJumpUrl(jumpUrl);
            existing.setIsRead(0);
            iHostingMessageNotificationService.updateById(existing);
        } else {
            HostingMessageNotification notification = new HostingMessageNotification();
            notification.setUserId(userId);
            notification.setStudentId(studentId);
            notification.setRoleType(roleType);
            notification.setMsgType(MessageType.CHAT.getCode());
            notification.setTitle(resolvedTitle);
            notification.setContent(resolvedContent);
            notification.setBizType(MessageType.CHAT.getCode());
            notification.setBizId(sessionId);
            notification.setJumpUrl(jumpUrl);
            notification.setIsRead(0);
            iHostingMessageNotificationService.save(notification);
        }
        hostingPushNotificationHelper.push(userId, roleType, resolvedTitle, resolvedContent, jumpUrl, sessionId);
    }

        /**
     * send
     */
public void send(Long userId, Integer roleType, String msgType, String title, String content,
                     String bizType, Long bizId, String jumpUrl) {
        send(userId, null, roleType, msgType, title, content, bizType, bizId, jumpUrl);
    }

    @Override
    public void send(Long userId, Long studentId, Integer roleType, String msgType, String title, String content,
                     String bizType, Long bizId, String jumpUrl) {
        if (existsNotification(userId, studentId, roleType, bizType, bizId)) {
            return;
        }
        String studentName = resolveStudentName(studentId);
        String resolvedTitle = applyStudentNameToTitle(studentName, title, content);
        String resolvedContent = applyStudentNameToContent(studentName, content);
        HostingMessageNotification notification = new HostingMessageNotification();
        notification.setUserId(userId);
        notification.setStudentId(studentId);
        notification.setRoleType(roleType);
        notification.setMsgType(msgType);
        notification.setTitle(resolvedTitle);
        notification.setContent(resolvedContent);
        notification.setBizType(bizType);
        notification.setBizId(bizId);
        notification.setJumpUrl(jumpUrl);
        notification.setIsRead(0);
        iHostingMessageNotificationService.save(notification);
        hostingPushNotificationHelper.push(userId, roleType, resolvedTitle, resolvedContent, jumpUrl, bizId);
    }

    @Override
    public HostingMessageBriefVo latestByStudent(Long userId, Integer roleType, Long studentId) {
        QueryWrapper<HostingMessageNotification> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(HostingMessageNotification::getUserId, userId)
                .eq(HostingMessageNotification::getRoleType, roleType)
                .eq(studentId != null, HostingMessageNotification::getStudentId, studentId)
                .orderByDesc(HostingMessageNotification::getCreateTime)
                .last("limit 1");
        return toBriefVo(iHostingMessageNotificationService.getOne(qw));
    }

    @Override
    public HostingMessageBriefVo latest(Long userId, Integer roleType) {
        QueryWrapper<HostingMessageNotification> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(HostingMessageNotification::getUserId, userId)
                .eq(HostingMessageNotification::getRoleType, roleType)
                .orderByDesc(HostingMessageNotification::getCreateTime)
                .last("limit 1");
        return toBriefVo(iHostingMessageNotificationService.getOne(qw));
    }

    private boolean existsNotification(Long userId, Long studentId, Integer roleType, String bizType, Long bizId) {
        if (userId == null || StringUtils.isBlank(bizType) || bizId == null) {
            return false;
        }
        QueryWrapper<HostingMessageNotification> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(HostingMessageNotification::getUserId, userId)
                .eq(HostingMessageNotification::getRoleType, roleType)
                .eq(HostingMessageNotification::getBizType, bizType)
                .eq(HostingMessageNotification::getBizId, bizId)
                .eq(studentId != null, HostingMessageNotification::getStudentId, studentId);
        return iHostingMessageNotificationService.count(qw) > 0;
    }

    private String resolveStudentName(Long studentId) {
        if (studentId == null) {
            return null;
        }
        StudentProfile student = iStudentProfileService.getById(studentId);
        if (student == null || StringUtils.isBlank(student.getName())) {
            return null;
        }
        return student.getName().trim();
    }

    private String applyStudentNameToTitle(String studentName, String title, String content) {
        if (StringUtils.isBlank(studentName) || StringUtils.isBlank(title)) {
            return title;
        }
        if (title.contains(studentName) || StringUtils.contains(content, studentName)) {
            return title;
        }
        String prefix = "【" + studentName + "】";
        if (title.startsWith(prefix)) {
            return title;
        }
        return prefix + title;
    }

    private String applyStudentNameToContent(String studentName, String content) {
        if (StringUtils.isBlank(studentName) || StringUtils.isBlank(content)) {
            return content;
        }
        if (content.contains(studentName)) {
            return content;
        }
        if (content.contains("学员")) {
            return content.replace("学员", studentName);
        }
        return studentName + "：" + content;
    }

    private void fillStudentNames(List<HostingMessageVo> voList) {
        if (CollectionUtils.isEmpty(voList)) {
            return;
        }
        List<Long> studentIds = voList.stream()
                .map(HostingMessageVo::getStudentId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (CollectionUtils.isEmpty(studentIds)) {
            return;
        }
        Map<Long, String> nameMap = iStudentProfileService.listByIds(studentIds).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(StudentProfile::getId, StudentProfile::getName, (left, right) -> left));
        for (HostingMessageVo vo : voList) {
            if (vo.getStudentId() != null) {
                vo.setStudentName(nameMap.get(vo.getStudentId()));
            }
        }
    }

    private HostingMessageBriefVo toBriefVo(HostingMessageNotification msg) {
        if (msg == null) {
            return null;
        }
        HostingMessageBriefVo vo = new HostingMessageBriefVo();
        BeanUtils.copyProperties(msg, vo);
        vo.setStudentName(resolveStudentName(msg.getStudentId()));
        return vo;
    }

        /**
     * notify Teachers By Student
     */
public void notifyTeachersByStudent(Long studentId, String msgType, String title, String content,
                                        String bizType, Long bizId, String jumpUrl) {
        StudentProfile student = iStudentProfileService.getById(studentId);
        if (Objects.isNull(student) || Objects.isNull(student.getClassId())) {
            return;
        }
        QueryWrapper<TeacherClassRelation> qw = new QueryWrapper<>();
        qw.lambda().eq(TeacherClassRelation::getClassId, student.getClassId());
        List<TeacherClassRelation> relations = iTeacherClassRelationService.list(qw);
        if (CollectionUtils.isEmpty(relations)) {
            return;
        }
        for (TeacherClassRelation relation : relations) {
            send(relation.getTeacherUserId(), studentId, HostingRoleType.TEACHER.getCode(),
                    msgType, title, content, bizType, bizId, jumpUrl);
        }
    }
}
