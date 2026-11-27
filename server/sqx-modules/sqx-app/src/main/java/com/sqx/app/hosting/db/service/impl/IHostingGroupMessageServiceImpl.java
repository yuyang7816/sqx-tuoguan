package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.HostingGroupMessageMapper;
import com.sqx.app.hosting.db.service.IHostingGroupMessageService;
import com.sqx.app.hosting.domain.entity.HostingGroupMessage;
import org.springframework.stereotype.Service;



/**
 * Hosting Group Message 数据服务实现。
 */
@Service
public class IHostingGroupMessageServiceImpl extends ServiceImpl<HostingGroupMessageMapper, HostingGroupMessage> implements IHostingGroupMessageService {
}
