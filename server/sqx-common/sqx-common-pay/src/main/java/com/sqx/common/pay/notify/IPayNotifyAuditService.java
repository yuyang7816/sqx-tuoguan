package com.sqx.common.pay.notify;

/**
 * 支付回调审计日志（可选实现，用于落库原始回调内容）。
 */
public interface IPayNotifyAuditService {

    void logCallback(String channel, String payNo, String callbackBody, boolean success);
}
