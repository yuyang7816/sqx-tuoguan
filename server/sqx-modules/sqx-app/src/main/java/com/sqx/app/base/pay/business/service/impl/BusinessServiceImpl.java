package com.sqx.app.base.pay.business.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.sqx.app.base.pay.business.service.BusinessService;
import com.sqx.app.base.pay.domain.BusinessParam;
import com.sqx.app.base.pay.enums.BusinessType;
import com.sqx.app.hosting.db.service.IBillOrderService;
import com.sqx.app.hosting.db.service.IPaymentOrderService;
import com.sqx.app.hosting.domain.entity.BillOrder;
import com.sqx.app.hosting.domain.entity.PaymentOrder;
import com.sqx.app.hosting.enums.BillStatus;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.enums.PaymentStatus;
import com.sqx.common.core.exception.BizException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * @author chengming
 * @since 2025/4/21
 */
@Slf4j
@Service
public class BusinessServiceImpl implements BusinessService {

    @Resource
    private IPaymentOrderService iPaymentOrderService;
    @Resource
    private IBillOrderService iBillOrderService;

        /**
     * process
     */
public void process(BusinessParam param) {
        log.info("支付业务处理, businessType={}", param.getBusinessType());
        BusinessType businessType = BusinessType.fromCode(param.getBusinessType());
        if (BusinessType.HOSTING_BILL.equals(businessType)) {
            validateHostingBill(param);
        }
    }

    private void validateHostingBill(BusinessParam param) {
        QueryWrapper<PaymentOrder> qw = new QueryWrapper<>();
        qw.lambda().eq(PaymentOrder::getPayNo, param.getOrderNo());
        PaymentOrder paymentOrder = iPaymentOrderService.getOne(qw);
        if (Objects.isNull(paymentOrder)) {
            throw new BizException(HostingError.PAYMENT_NOT_FOUND);
        }
        BillOrder bill = iBillOrderService.getById(paymentOrder.getBillId());
        if (Objects.isNull(bill)) {
            throw new BizException(HostingError.BILL_NOT_FOUND);
        }
        if (BillStatus.PAID.getCode().equals(bill.getStatus())) {
            throw new BizException(HostingError.BILL_ALREADY_PAID);
        }
        paymentOrder.setStatus(PaymentStatus.PAYING.getCode());
        iPaymentOrderService.updateById(paymentOrder);
    }
}
