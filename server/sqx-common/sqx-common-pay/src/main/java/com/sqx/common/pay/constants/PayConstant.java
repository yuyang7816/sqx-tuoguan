package com.sqx.common.pay.constants;

import java.util.List;
import java.util.Map;

/**
 * @author chengming
 * @since 2026/2/11
 */
public interface PayConstant {

    /**
     * 微信登录 / 支付统一配置键（sys_config.param_key）。
     * 小程序登录与小程序支付共用 {@link User#MA_APP_ID} + {@link User#MA_SECRET}，勿再维护 pay_wx_* / sys_user_ma_appid 等重复键。
     */
    interface Wx {
        /** 微信商户号 */
        String MCH_ID = "pay_wechat_mch_id";
        /** 微信商户 API v2 密钥 */
        String MCH_KEY = "pay_wechat_mch_key";
        /** 微信支付 p12 证书路径（退款等） */
        String KEY_PATH = "sys_wx_key_path";

        /** 用户端各端 AppID / 小程序 Secret */
        interface User {
            /** App 微信支付 AppID */
            String APP_ID = "sys_wechat_app_appid";
            /** 公众号 / 微信内置浏览器 JSAPI AppID */
            String MP_APP_ID = "sys_wechat_h5_appid";
            /** 小程序 AppID（登录、绑 openId、小程序 JSAPI 支付共用） */
            String MA_APP_ID = "sys_wechat_jsapi_appid";
            /** 小程序 AppSecret（登录、手机号、订阅消息等共用） */
            String MA_SECRET = "sys_user_ma_secret";
        }
    }

    /**
     * 零钱支付（钱包余额）配置键（sys_config.param_key）。
     * 正式上线将 {@link Wallet#ENABLED} 设为 {@code 0} 即可关闭。
     */
    interface Wallet {
        /** 是否开启零钱支付：1/true 开启，0/false 或未配置则关闭 */
        String ENABLED = "pay_wallet_enabled";
    }
}
