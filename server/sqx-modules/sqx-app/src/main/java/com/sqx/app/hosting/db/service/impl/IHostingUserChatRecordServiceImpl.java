package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.HostingUserChatRecordMapper;
import com.sqx.app.hosting.db.service.IHostingUserChatRecordService;
import com.sqx.app.hosting.domain.entity.HostingUserChatRecord;
import org.springframework.stereotype.Service;



/**
 * Hosting User Chat Record 数据服务实现。
 */
@Service
public class IHostingUserChatRecordServiceImpl extends ServiceImpl<HostingUserChatRecordMapper, HostingUserChatRecord> implements IHostingUserChatRecordService {
}
