package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.PaymentCallbackLogMapper;
import com.sqx.app.hosting.db.service.IPaymentCallbackLogService;
import com.sqx.app.hosting.domain.entity.PaymentCallbackLog;
import org.springframework.stereotype.Service;



/**
 * Payment Callback Log 数据服务实现。
 */
@Service
public class IPaymentCallbackLogServiceImpl extends ServiceImpl<PaymentCallbackLogMapper, PaymentCallbackLog> implements IPaymentCallbackLogService {
}
