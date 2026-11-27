package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.MessageRecordMapper;
import com.sqx.app.hosting.db.service.IMessageRecordService;
import com.sqx.app.hosting.domain.entity.MessageRecord;
import org.springframework.stereotype.Service;



/**
 * Message Record 数据服务实现。
 */
@Service
public class IMessageRecordServiceImpl extends ServiceImpl<MessageRecordMapper, MessageRecord> implements IMessageRecordService {
}
