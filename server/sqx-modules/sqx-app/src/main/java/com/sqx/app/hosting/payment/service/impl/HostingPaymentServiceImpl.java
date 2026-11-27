package com.sqx.app.hosting.payment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.sqx.app.base.enums.ClientEnum;
import com.sqx.app.base.pay.business.service.BusinessService;
import com.sqx.app.base.pay.domain.BusinessParam;
import com.sqx.app.base.pay.enums.BusinessType;
import com.sqx.app.base.pay.utils.PayRequestHelper;
import com.sqx.app.base.utils.RequestUtil;
import com.sqx.app.hosting.db.service.IBillOrderService;
import com.sqx.app.hosting.db.service.IPaymentOrderService;
import com.sqx.app.hosting.domain.bo.HostingPayCreateBo;
import com.sqx.app.hosting.domain.bo.HostingPayResultBo;
import com.sqx.app.hosting.domain.entity.BillOrder;
import com.sqx.app.hosting.domain.entity.PaymentOrder;
import com.sqx.app.hosting.domain.vo.HostingPayResultVo;
import com.sqx.app.hosting.enums.BillStatus;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.enums.PaymentStatus;
import com.sqx.app.hosting.payment.service.HostingPaymentService;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.core.utils.GenUtil;
import com.sqx.common.pay.domain.UnifiedPayRequest;
import com.sqx.common.pay.enums.PayChannel;
import com.sqx.common.pay.service.IPayService;
import com.sqx.common.redis.utils.ConfigUtil;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;



/**
 * 托管账单支付下单与回调处理服务实现。
 */
@Service
public class HostingPaymentServiceImpl implements HostingPaymentService {

    private static final String NOTIFY_URL = "/app/base/pay/notify/%s";

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private IBillOrderService iBillOrderService;
    @Resource
    private IPaymentOrderService iPaymentOrderService;
    @Resource
    private BusinessService businessService;
    @Resource
    private IPayService iPayService;

    /**
     * 发起托管账单支付，支持 App/H5/小程序/微信内置浏览器等多端。
     */
    public String createPay(HostingPayCreateBo bo) {
        hostingContextHelper.requireParent();
        Long userId = hostingContextHelper.getCurrentUserId();
        PayRequestHelper.validate(bo.getChannel(), bo.getTradeType(), bo.getOpenId(), bo.getRedirectUri(), bo.getWxScene());
        PayChannel payChannel = PayRequestHelper.resolveChannel(bo.getChannel());
        String channelCode = payChannel.getCode();

        BillOrder bill = iBillOrderService.getById(bo.getBillId());
        if (Objects.isNull(bill) || !Objects.equals(bill.getParentUserId(), userId)) {
            throw new BizException(HostingError.BILL_NOT_FOUND);
        }
        if (BillStatus.PAID.getCode().equals(bill.getStatus())) {
            throw new BizException(HostingError.BILL_ALREADY_PAID);
        }

        String payNo = "HP" + GenUtil.genOrderNo();
        PaymentOrder paymentOrder = new PaymentOrder();
        paymentOrder.setPayNo(payNo);
        paymentOrder.setBillId(bill.getId());
        paymentOrder.setParentUserId(userId);
        paymentOrder.setAmount(bill.getActualAmount());
        paymentOrder.setChannel(channelCode);
        paymentOrder.setStatus(PaymentStatus.PENDING.getCode());
        iPaymentOrderService.save(paymentOrder);

        bill.setStatus(BillStatus.PAYING.getCode());
        iBillOrderService.updateById(bill);

        BusinessParam param = new BusinessParam();
        param.setOrderNo(payNo);
        param.setUserId(userId);
        param.setOpenId(bo.getOpenId());
        param.setBusinessType(BusinessType.HOSTING_BILL.getCode());
        param.setTradeType(bo.getTradeType());
        param.setRedirectUri(bo.getRedirectUri());
        param.setAmount(bill.getActualAmount());
        param.setChannel(channelCode);
        Map<String, Object> ext = new HashMap<>();
        ext.put("billId", bill.getId());
        param.setExtensions(ext);
        businessService.process(param);

        UnifiedPayRequest request = buildPayRequest(param, bill, bo.getWxScene());
        try {
            return iPayService.unifiedPay(request);
        } catch (BizException e) {
            markPayCreateFailed(paymentOrder, bill);
            throw e;
        } catch (Exception e) {
            markPayCreateFailed(paymentOrder, bill);
            throw new BizException("支付失败");
        }
    }

    @Override
    public HostingPayResultVo queryResult(HostingPayResultBo bo) {
        hostingContextHelper.requireParent();
        Long userId = hostingContextHelper.getCurrentUserId();
        if (Objects.isNull(bo.getBillId()) && org.apache.commons.lang3.StringUtils.isBlank(bo.getPayNo())) {
            throw new BizException("账单ID或支付单号不能为空");
        }

        BillOrder bill = null;
        PaymentOrder paymentOrder = null;
        if (org.apache.commons.lang3.StringUtils.isNotBlank(bo.getPayNo())) {
            QueryWrapper<PaymentOrder> payQw = new QueryWrapper<>();
            payQw.lambda().eq(PaymentOrder::getPayNo, bo.getPayNo());
            paymentOrder = iPaymentOrderService.getOne(payQw);
            if (Objects.isNull(paymentOrder) || !Objects.equals(paymentOrder.getParentUserId(), userId)) {
                throw new BizException(HostingError.PAYMENT_NOT_FOUND);
            }
            bill = iBillOrderService.getById(paymentOrder.getBillId());
        } else {
            bill = iBillOrderService.getById(bo.getBillId());
            if (Objects.isNull(bill) || !Objects.equals(bill.getParentUserId(), userId)) {
                throw new BizException(HostingError.BILL_NOT_FOUND);
            }
            QueryWrapper<PaymentOrder> payQw = new QueryWrapper<>();
            payQw.lambda()
                    .eq(PaymentOrder::getBillId, bill.getId())
                    .eq(PaymentOrder::getParentUserId, userId)
                    .orderByDesc(PaymentOrder::getId)
                    .last("limit 1");
            paymentOrder = iPaymentOrderService.getOne(payQw);
        }

        if (Objects.isNull(bill)) {
            throw new BizException(HostingError.BILL_NOT_FOUND);
        }

        HostingPayResultVo vo = new HostingPayResultVo();
        vo.setBillId(bill.getId());
        vo.setBillStatus(bill.getStatus());
        vo.setBillStatusText(resolveBillStatusText(bill.getStatus()));
        vo.setPaid(BillStatus.PAID.getCode().equals(bill.getStatus()));
        vo.setPayTime(bill.getPayTime());
        if (Objects.nonNull(paymentOrder)) {
            vo.setPayNo(paymentOrder.getPayNo());
            vo.setPaymentStatus(paymentOrder.getStatus());
            vo.setPaymentStatusText(resolvePaymentStatusText(paymentOrder.getStatus()));
            vo.setAmount(paymentOrder.getAmount());
            vo.setChannel(paymentOrder.getChannel());
            if (PaymentStatus.SUCCESS.getCode().equals(paymentOrder.getStatus())) {
                vo.setPaid(true);
            }
        } else {
            vo.setAmount(bill.getActualAmount());
        }
        return vo;
    }

    private String resolveBillStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        for (BillStatus item : BillStatus.values()) {
            if (Objects.equals(item.getCode(), status)) {
                return item.getDesc();
            }
        }
        return "未知";
    }

    private String resolvePaymentStatusText(Integer status) {
        if (status == null) {
            return "未知";
        }
        for (PaymentStatus item : PaymentStatus.values()) {
            if (Objects.equals(item.getCode(), status)) {
                return item.getDesc();
            }
        }
        return "未知";
    }

    private UnifiedPayRequest buildPayRequest(BusinessParam param, BillOrder bill, String wxScene) {
        String clientType = RequestUtil.getClientType();
        ClientEnum client = ClientEnum.fromCode(clientType);
        String domain = ConfigUtil.getConfigValue(client.getDomain());
        PayChannel payChannel = PayChannel.fromCode(param.getChannel());

        UnifiedPayRequest.UnifiedPayRequestBuilder builder = UnifiedPayRequest.builder()
                .orderNo(param.getOrderNo())
                .tradeType(param.getTradeType())
                .amount(param.getAmount())
                .channel(param.getChannel())
                .userId(param.getUserId())
                .returnUrl(param.getRedirectUri())
                .clientIp(RequestUtil.getClientIp())
                .openId(param.getOpenId())
                .notifyUrl(domain + String.format(NOTIFY_URL, payChannel.getValue()))
                .subject(bill.getTitle());

        if (Objects.equals(payChannel, PayChannel.WX)) {
            builder.appId(PayRequestHelper.resolveWxAppId(param.getTradeType(), wxScene));
        }

        return builder.build();
    }

    private void markPayCreateFailed(PaymentOrder paymentOrder, BillOrder bill) {
        if (paymentOrder != null && paymentOrder.getId() != null) {
            paymentOrder.setStatus(PaymentStatus.FAILED.getCode());
            iPaymentOrderService.updateById(paymentOrder);
        }
        if (bill != null && bill.getId() != null
                && BillStatus.PAYING.getCode().equals(bill.getStatus())) {
            bill.setStatus(BillStatus.PENDING.getCode());
            iBillOrderService.updateById(bill);
        }
    }
}
