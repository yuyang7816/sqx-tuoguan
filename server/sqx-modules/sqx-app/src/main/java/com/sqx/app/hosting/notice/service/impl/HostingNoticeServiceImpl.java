package com.sqx.app.hosting.notice.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sqx.app.hosting.db.service.IHostingMessageNotificationService;
import com.sqx.app.hosting.db.service.INoticeAnnouncementService;
import com.sqx.app.hosting.domain.bo.NoticePageBo;
import com.sqx.app.hosting.domain.bo.NoticeReadBo;
import com.sqx.app.hosting.domain.entity.HostingMessageNotification;
import com.sqx.app.hosting.domain.entity.NoticeAnnouncement;
import com.sqx.app.hosting.domain.vo.NoticeBriefVo;
import com.sqx.app.hosting.domain.vo.NoticeDetailVo;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.app.hosting.enums.MessageType;
import com.sqx.app.hosting.notice.service.HostingNoticeService;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.mybatis.utils.PageUtil;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class HostingNoticeServiceImpl implements HostingNoticeService {

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private INoticeAnnouncementService noticeAnnouncementService;
    @Resource
    private IHostingMessageNotificationService messageNotificationService;

    @Override
    public IPage<NoticeBriefVo> list(NoticePageBo bo) {
        Integer roleType = bo.getRoleType() == null ? HostingRoleType.PARENT.getCode() : bo.getRoleType();
        if (HostingRoleType.PARENT.getCode().equals(roleType)) {
            hostingContextHelper.requireParent();
        } else {
            hostingContextHelper.requireTeacher();
        }
        Page<NoticeAnnouncement> page = PageUtil.initPage(bo.getPage(), bo.getLimit());
        QueryWrapper<NoticeAnnouncement> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(NoticeAnnouncement::getStatus, 1)
                .eq(bo.getNoticeType() != null, NoticeAnnouncement::getNoticeType, bo.getNoticeType())
                .orderByDesc(NoticeAnnouncement::getPublishTime);
        IPage<NoticeAnnouncement> iPage = noticeAnnouncementService.page(page, qw);
        Long userId = hostingContextHelper.getCurrentUserId();
        List<NoticeBriefVo> voList = iPage.getRecords().stream().map(item -> {
            NoticeBriefVo vo = new NoticeBriefVo();
            BeanUtils.copyProperties(item, vo);
            return vo;
        }).collect(Collectors.toList());
        markReadFlags(userId, roleType, voList);
        return PageUtil.copyPage(iPage, voList);
    }

    @Override
    public NoticeDetailVo detail(Long noticeId, Integer roleType) {
        Integer resolvedRole = roleType == null ? HostingRoleType.PARENT.getCode() : roleType;
        if (HostingRoleType.PARENT.getCode().equals(resolvedRole)) {
            hostingContextHelper.requireParent();
        } else {
            hostingContextHelper.requireTeacher();
        }
        NoticeAnnouncement notice = noticeAnnouncementService.getById(noticeId);
        if (notice == null || !Objects.equals(notice.getStatus(), 1)) {
            throw new BizException(HostingError.INFO_NOT_FOUND);
        }
        NoticeDetailVo vo = new NoticeDetailVo();
        BeanUtils.copyProperties(notice, vo);
        vo.setRead(isNoticeRead(hostingContextHelper.getCurrentUserId(), resolvedRole, noticeId));
        return vo;
    }

    @Override
    public void read(NoticeReadBo bo) {
        Integer roleType = bo.getRoleType() == null ? HostingRoleType.PARENT.getCode() : bo.getRoleType();
        if (HostingRoleType.PARENT.getCode().equals(roleType)) {
            hostingContextHelper.requireParent();
        } else {
            hostingContextHelper.requireTeacher();
        }
        NoticeAnnouncement notice = noticeAnnouncementService.getById(bo.getNoticeId());
        if (notice == null) {
            throw new BizException(HostingError.INFO_NOT_FOUND);
        }
        Long userId = hostingContextHelper.getCurrentUserId();
        QueryWrapper<HostingMessageNotification> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(HostingMessageNotification::getUserId, userId)
                .eq(HostingMessageNotification::getRoleType, roleType)
                .eq(HostingMessageNotification::getBizType, "notice")
                .eq(HostingMessageNotification::getBizId, bo.getNoticeId())
                .last("limit 1");
        HostingMessageNotification notification = messageNotificationService.getOne(qw);
        if (notification == null) {
            notification = new HostingMessageNotification();
            notification.setUserId(userId);
            notification.setRoleType(roleType);
            notification.setMsgType(MessageType.NOTICE.getCode());
            notification.setTitle(notice.getTitle());
            notification.setContent(notice.getContent());
            notification.setBizType("notice");
            notification.setBizId(notice.getId());
            notification.setIsRead(1);
            messageNotificationService.save(notification);
            return;
        }
        notification.setIsRead(1);
        messageNotificationService.updateById(notification);
    }

    private void markReadFlags(Long userId, Integer roleType, List<NoticeBriefVo> list) {
        for (NoticeBriefVo vo : list) {
            vo.setRead(isNoticeRead(userId, roleType, vo.getId()));
        }
    }

    private boolean isNoticeRead(Long userId, Integer roleType, Long noticeId) {
        QueryWrapper<HostingMessageNotification> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(HostingMessageNotification::getUserId, userId)
                .eq(HostingMessageNotification::getRoleType, roleType)
                .eq(HostingMessageNotification::getBizType, "notice")
                .eq(HostingMessageNotification::getBizId, noticeId)
                .eq(HostingMessageNotification::getIsRead, 1)
                .last("limit 1");
        return messageNotificationService.count(qw) > 0;
    }
}
