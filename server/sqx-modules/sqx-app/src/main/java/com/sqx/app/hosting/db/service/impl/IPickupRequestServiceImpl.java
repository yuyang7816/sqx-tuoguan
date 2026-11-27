package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.PickupRequestMapper;
import com.sqx.app.hosting.db.service.IPickupRequestService;
import com.sqx.app.hosting.domain.entity.PickupRequest;
import org.springframework.stereotype.Service;



/**
 * Pickup Request 数据服务实现。
 */
@Service
public class IPickupRequestServiceImpl extends ServiceImpl<PickupRequestMapper, PickupRequest> implements IPickupRequestService {
}
