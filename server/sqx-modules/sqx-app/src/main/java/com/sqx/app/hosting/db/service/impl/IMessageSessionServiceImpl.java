package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.MessageSessionMapper;
import com.sqx.app.hosting.db.service.IMessageSessionService;
import com.sqx.app.hosting.domain.entity.MessageSession;
import org.springframework.stereotype.Service;



/**
 * Message Session 数据服务实现。
 */
@Service
public class IMessageSessionServiceImpl extends ServiceImpl<MessageSessionMapper, MessageSession> implements IMessageSessionService {
}
