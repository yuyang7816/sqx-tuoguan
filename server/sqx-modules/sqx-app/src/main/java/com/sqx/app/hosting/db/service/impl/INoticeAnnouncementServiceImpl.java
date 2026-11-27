package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.NoticeAnnouncementMapper;
import com.sqx.app.hosting.db.service.INoticeAnnouncementService;
import com.sqx.app.hosting.domain.entity.NoticeAnnouncement;
import org.springframework.stereotype.Service;



/**
 * Notice Announcement 数据服务实现。
 */
@Service
public class INoticeAnnouncementServiceImpl extends ServiceImpl<NoticeAnnouncementMapper, NoticeAnnouncement> implements INoticeAnnouncementService {
}
