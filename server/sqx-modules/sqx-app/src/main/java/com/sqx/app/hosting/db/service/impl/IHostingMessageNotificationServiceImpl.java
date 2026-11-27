package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.HostingMessageNotificationMapper;
import com.sqx.app.hosting.db.service.IHostingMessageNotificationService;
import com.sqx.app.hosting.domain.entity.HostingMessageNotification;
import org.springframework.stereotype.Service;



/**
 * Hosting Message Notification 数据服务实现。
 */
@Service
public class IHostingMessageNotificationServiceImpl extends ServiceImpl<HostingMessageNotificationMapper, HostingMessageNotification> implements IHostingMessageNotificationService {
}
