package com.sqx.app.base.pay.utils;

import com.sqx.common.core.exception.BizException;
import com.sqx.common.pay.enums.PayChannel;
import com.sqx.common.pay.enums.PayConfigCache;
import com.sqx.common.pay.enums.PayTradeType;
import com.sqx.common.pay.enums.WxPayScene;
import com.sqx.common.redis.utils.ConfigUtil;
import org.apache.commons.lang3.StringUtils;

import java.util.Objects;

/**
 * 统一支付请求参数校验与微信 appId 解析。
 */
public final class PayRequestHelper {

    private PayRequestHelper() {
    }

    public static PayChannel resolveChannel(String channel) {
        return PayChannel.fromCode(channel);
    }

    public static PayTradeType resolveTradeType(String tradeType) {
        return PayTradeType.fromCode(tradeType);
    }

    public static void validate(String channel, String tradeType, String openId, String redirectUri, String wxScene) {
        PayChannel payChannel = resolveChannel(channel);
        PayTradeType payTradeType = resolveTradeType(tradeType);
        validateCombination(payChannel, payTradeType);

        if (Objects.equals(payChannel, PayChannel.WX) && Objects.equals(payTradeType, PayTradeType.JSAPI)) {
            if (StringUtils.isBlank(openId)) {
                throw new BizException("微信 JSAPI 支付必须传入 openId");
            }
            WxPayScene.fromCode(wxScene);
        }

        if (Objects.equals(payChannel, PayChannel.ALI) && Objects.equals(payTradeType, PayTradeType.H5)) {
            if (StringUtils.isBlank(redirectUri)) {
                throw new BizException("支付宝 H5 支付必须传入 redirectUri");
            }
        }
    }

    private static void validateCombination(PayChannel channel, PayTradeType tradeType) {
        if (Objects.equals(channel, PayChannel.WALLET)) {
            // 零钱为站内同步支付，各端 tradeType 仅作透传，统一放行
            return;
        }

        if (Objects.equals(channel, PayChannel.ALI)) {
            if (Objects.equals(tradeType, PayTradeType.APP)
                    || Objects.equals(tradeType, PayTradeType.H5)
                    || Objects.equals(tradeType, PayTradeType.NATIVE)) {
                return;
            }
            throw new BizException("支付宝仅支持 tradeType=APP/H5/NATIVE");
        }

        if (Objects.equals(channel, PayChannel.WX)) {
            if (Objects.equals(tradeType, PayTradeType.JSAPI)
                    || Objects.equals(tradeType, PayTradeType.APP)
                    || Objects.equals(tradeType, PayTradeType.H5)) {
                return;
            }
            throw new BizException("微信支付仅支持 tradeType=JSAPI/APP/H5");
        }
    }

    public static String resolveWxAppId(String tradeType, String wxScene) {
        PayTradeType payTradeType = resolveTradeType(tradeType);
        if (Objects.equals(payTradeType, PayTradeType.APP)) {
            return ConfigUtil.getConfigValue(PayConfigCache.WX_APP_ID.getCode());
        }
        if (Objects.equals(payTradeType, PayTradeType.H5)) {
            return ConfigUtil.getConfigValue(PayConfigCache.WX_H5_APP_ID.getCode());
        }
        if (Objects.equals(payTradeType, PayTradeType.JSAPI)) {
            WxPayScene scene = WxPayScene.fromCode(wxScene);
            return ConfigUtil.getConfigValue(scene.getAppIdConfigKey());
        }
        throw new BizException("当前交易类型无需微信 appId");
    }
}
