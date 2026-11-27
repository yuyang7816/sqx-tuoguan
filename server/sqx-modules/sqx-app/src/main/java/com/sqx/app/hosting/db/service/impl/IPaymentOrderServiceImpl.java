package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.PaymentOrderMapper;
import com.sqx.app.hosting.db.service.IPaymentOrderService;
import com.sqx.app.hosting.domain.entity.PaymentOrder;
import org.springframework.stereotype.Service;



/**
 * Payment Order 数据服务实现。
 */
@Service
public class IPaymentOrderServiceImpl extends ServiceImpl<PaymentOrderMapper, PaymentOrder> implements IPaymentOrderService {
}
