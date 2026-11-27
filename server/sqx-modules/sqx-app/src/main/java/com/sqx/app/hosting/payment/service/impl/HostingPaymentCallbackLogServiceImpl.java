package com.sqx.app.hosting.payment.service.impl;

import com.sqx.app.hosting.db.service.IPaymentCallbackLogService;
import com.sqx.app.hosting.domain.entity.PaymentCallbackLog;
import com.sqx.common.pay.notify.IPayNotifyAuditService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 托管支付回调日志落库。
 */
@Service
public class HostingPaymentCallbackLogServiceImpl implements IPayNotifyAuditService {

    private static final int STATUS_SUCCESS = 1;
    private static final int STATUS_FAIL = 2;
    private static final String UNKNOWN_PAY_NO = "UNKNOWN";

    @Resource
    private IPaymentCallbackLogService iPaymentCallbackLogService;

    @Override
    public void logCallback(String channel, String payNo, String callbackBody, boolean success) {
        PaymentCallbackLog log = new PaymentCallbackLog();
        log.setPayNo(StringUtils.isBlank(payNo) ? UNKNOWN_PAY_NO : payNo);
        log.setChannel(channel);
        log.setCallbackBody(callbackBody);
        log.setStatus(success ? STATUS_SUCCESS : STATUS_FAIL);
        iPaymentCallbackLogService.save(log);
    }
}
