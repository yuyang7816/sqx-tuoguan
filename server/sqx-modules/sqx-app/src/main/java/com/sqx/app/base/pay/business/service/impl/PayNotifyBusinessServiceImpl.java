package com.sqx.app.base.pay.business.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.sqx.app.hosting.db.service.IBillOrderService;
import com.sqx.app.hosting.db.service.IPaymentOrderService;
import com.sqx.app.hosting.domain.entity.BillOrder;
import com.sqx.app.hosting.domain.entity.PaymentOrder;
import com.sqx.app.hosting.contract.service.HostingContractService;
import com.sqx.app.hosting.enums.BillStatus;
import com.sqx.app.hosting.enums.HostingRoleType;
import com.sqx.app.hosting.enums.MessageType;
import com.sqx.app.hosting.enums.PaymentStatus;
import com.sqx.app.hosting.message.service.HostingNotificationService;
import com.sqx.common.pay.notify.IPayNotifyBusinessService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * @author chengming
 * @since 2025/4/21
 *
 * 回调业务
 */
@Slf4j
@Service
public class PayNotifyBusinessServiceImpl implements IPayNotifyBusinessService {

    @Resource
    private IPaymentOrderService iPaymentOrderService;
    @Resource
    private IBillOrderService iBillOrderService;
    @Resource
    private HostingNotificationService hostingNotificationService;
    @Resource
    private HostingContractService hostingContractService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onPaymentSuccess(String channel, String outTradeNo, String tradeNo) {
        log.info("支付回调成功, outTradeNo={}, tradeNo={}", outTradeNo, tradeNo);
        PaymentOrder paymentOrder = getPaymentOrder(outTradeNo);
        if (Objects.isNull(paymentOrder)) {
            return;
        }
        if (PaymentStatus.SUCCESS.getCode().equals(paymentOrder.getStatus())) {
            return;
        }
        paymentOrder.setStatus(PaymentStatus.SUCCESS.getCode());
        paymentOrder.setTradeNo(tradeNo);
        paymentOrder.setChannel(channel);
        iPaymentOrderService.updateById(paymentOrder);

        BillOrder bill = iBillOrderService.getById(paymentOrder.getBillId());
        if (Objects.nonNull(bill)) {
            bill.setStatus(BillStatus.PAID.getCode());
            bill.setPayTime(LocalDateTime.now());
            bill.setPayChannel(channel);
            iBillOrderService.updateById(bill);
            hostingContractService.activateContractByBill(bill);

            hostingNotificationService.send(bill.getParentUserId(), bill.getStudentId(),
                    HostingRoleType.PARENT.getCode(), MessageType.PAYMENT.getCode(), "缴费成功",
                    "账单「" + bill.getTitle() + "」已支付成功", "payment", bill.getId(),
                    "/packageCenter/pages/payment/detail");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void onPaymentFailed(String channel, String outTradeNo, String tradeNo) {
        log.info("支付回调失败, outTradeNo={}, tradeNo={}", outTradeNo, tradeNo);
        PaymentOrder paymentOrder = getPaymentOrder(outTradeNo);
        if (Objects.isNull(paymentOrder)) {
            return;
        }
        paymentOrder.setStatus(PaymentStatus.FAILED.getCode());
        paymentOrder.setTradeNo(tradeNo);
        paymentOrder.setChannel(channel);
        iPaymentOrderService.updateById(paymentOrder);

        BillOrder bill = iBillOrderService.getById(paymentOrder.getBillId());
        if (Objects.nonNull(bill) && BillStatus.PAYING.getCode().equals(bill.getStatus())) {
            bill.setStatus(BillStatus.PENDING.getCode());
            iBillOrderService.updateById(bill);
        }
    }

    private PaymentOrder getPaymentOrder(String payNo) {
        QueryWrapper<PaymentOrder> qw = new QueryWrapper<>();
        qw.lambda().eq(PaymentOrder::getPayNo, payNo).last("limit 1");
        return iPaymentOrderService.getOne(qw);
    }
}
