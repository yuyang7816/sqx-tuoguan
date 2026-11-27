package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.AdminUserMessageMapper;
import com.sqx.app.hosting.db.service.IAdminUserMessageService;
import com.sqx.app.hosting.domain.entity.AdminUserMessage;
import org.springframework.stereotype.Service;



/**
 * Admin User Message 数据服务实现。
 */
@Service
public class IAdminUserMessageServiceImpl extends ServiceImpl<AdminUserMessageMapper, AdminUserMessage> implements IAdminUserMessageService {
}
