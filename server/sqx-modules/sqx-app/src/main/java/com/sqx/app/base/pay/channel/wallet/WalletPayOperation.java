package com.sqx.app.base.pay.channel.wallet;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.app.wallet.transaction.db.service.IUserWalletTransactionService;
import com.sqx.app.wallet.transaction.domain.entity.UserWalletTransaction;
import com.sqx.app.wallet.wallet.db.service.IUserWalletService;
import com.sqx.app.wallet.wallet.domain.entity.UserWallet;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.pay.constants.PayConstant;
import com.sqx.common.pay.domain.RefundRequest;
import com.sqx.common.pay.domain.UnifiedPayRequest;
import com.sqx.common.pay.enums.PayChannel;
import com.sqx.common.pay.notify.IPayNotifyBusinessService;
import com.sqx.common.pay.operation.IPayOperation;
import com.sqx.common.redis.utils.ConfigUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * 零钱（钱包余额）支付：同步扣款并走与微信/支付宝相同的支付成功业务回调。
 * 由 sys_config {@link PayConstant.Wallet#ENABLED} 控制开关，正式环境设为 0 即可关闭。
 */
@Slf4j
@Component
public class WalletPayOperation implements IPayOperation {

    private static final String PAID_PAYLOAD = "{\"paid\":true,\"channel\":\"wallet\"}";

    @Resource
    private IUserWalletService iUserWalletService;
    @Resource
    private IUserWalletTransactionService iUserWalletTransactionService;
    @Resource
    private ObjectProvider<IPayNotifyBusinessService> businessServiceProvider;

    @Override
    public boolean support(String channel) {
        return Objects.equals(PayChannel.WALLET.getCode(), channel);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String pay(UnifiedPayRequest request) {
        assertEnabled();
        if (Objects.isNull(request.getUserId())) {
            throw new BizException("零钱支付缺少用户信息");
        }
        if (Objects.isNull(request.getAmount()) || request.getAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException("支付金额无效");
        }

        UserWallet wallet = iUserWalletService.getOne(new LambdaQueryWrapper<UserWallet>()
                .eq(UserWallet::getUserId, request.getUserId())
                .last("limit 1"));
        if (Objects.isNull(wallet)) {
            throw new BizException("钱包不存在，请联系管理员");
        }

        BigDecimal amount = request.getAmount();
        if (amount.compareTo(BigDecimal.ZERO) > 0) {
            boolean ok = iUserWalletService.decr(request.getUserId(), amount);
            if (!ok) {
                throw new BizException("零钱余额不足");
            }
            recordConsume(request);
        }

        IPayNotifyBusinessService businessService = businessServiceProvider.getIfAvailable();
        if (Objects.isNull(businessService)) {
            throw new BizException("支付业务回调未配置");
        }
        String tradeNo = "WALLET" + request.getOrderNo();
        businessService.onPaymentSuccess(PayChannel.WALLET.getCode(), request.getOrderNo(), tradeNo);
        log.info("零钱支付成功, orderNo={}, userId={}, amount={}", request.getOrderNo(), request.getUserId(), amount);
        return PAID_PAYLOAD;
    }

    @Override
    public String refund(RefundRequest request) {
        throw new BizException("零钱支付暂不支持原路退款");
    }

    private void assertEnabled() {
        String value = ConfigUtil.getConfigValueOrDefault(PayConstant.Wallet.ENABLED);
        if (!"1".equals(value) && !"true".equalsIgnoreCase(value)) {
            throw new BizException("零钱支付未开启");
        }
    }

    private void recordConsume(UnifiedPayRequest request) {
        UserWalletTransaction transaction = new UserWalletTransaction();
        transaction.setUserId(request.getUserId());
        transaction.setAmount(request.getAmount());
        transaction.setTransactionType(2);
        transaction.setBizType(2);
        transaction.setStatus(2);
        transaction.setDirection(2);
        transaction.setTitle("零钱支付");
        transaction.setDescription(String.format("托管账单支付: %s", request.getOrderNo()));
        transaction.setExtraData(request.getOrderNo());
        try {
            iUserWalletTransactionService.save(transaction);
        } catch (Exception e) {
            log.warn("保存零钱支付流水失败, orderNo={}", request.getOrderNo(), e);
        }
    }
}
