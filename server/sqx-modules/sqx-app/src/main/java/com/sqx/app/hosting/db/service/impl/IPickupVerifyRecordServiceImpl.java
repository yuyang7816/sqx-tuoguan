package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.PickupVerifyRecordMapper;
import com.sqx.app.hosting.db.service.IPickupVerifyRecordService;
import com.sqx.app.hosting.domain.entity.PickupVerifyRecord;
import org.springframework.stereotype.Service;



/**
 * Pickup Verify Record 数据服务实现。
 */
@Service
public class IPickupVerifyRecordServiceImpl extends ServiceImpl<PickupVerifyRecordMapper, PickupVerifyRecord> implements IPickupVerifyRecordService {
}
