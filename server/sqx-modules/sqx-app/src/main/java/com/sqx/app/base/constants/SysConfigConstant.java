package com.sqx.app.base.constants;

/**
 * @author chengming
 * @since 2025/12/19
 */
public interface SysConfigConstant {

    /**
     * 系统配置
     */
    interface Sys {
        /**
         * 用户端小程序 AppID（登录 / 绑 openId / 支付 JSAPI 统一，同 pay 侧 sys_wechat_jsapi_appid）
         */
        String SYS_USER_MA_APPID = "sys_wechat_jsapi_appid";

        /**
         * 用户端小程序 AppSecret（登录 / 手机号 / 订阅消息等统一使用）
         */
        String SYS_USER_MA_SECRET = "sys_user_ma_secret";

        /**
         * h5服务域名配置
         */
        String SYS_H5_DOMAIN = "sys_h5_domain";
    }
}
