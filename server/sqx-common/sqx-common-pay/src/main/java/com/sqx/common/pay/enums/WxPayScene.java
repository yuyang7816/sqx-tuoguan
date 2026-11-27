package com.sqx.common.pay.enums;

import com.sqx.common.core.exception.BizException;
import org.apache.commons.lang3.StringUtils;

import java.util.Objects;

/**
 * 微信 JSAPI 支付场景，用于区分小程序与公众号/内置浏览器 appId。
 */
public enum WxPayScene {

    /**
     * 微信小程序支付
     */
    MINIAPP("miniapp", "微信小程序", PayConfigCache.WX_JSAPI_APP_ID.getCode()),

    /**
     * 微信公众号 / 微信内置浏览器 JSAPI 支付
     */
    MP("mp", "微信公众号/微信内置浏览器", PayConfigCache.WX_H5_APP_ID.getCode()),
    ;

    private final String code;
    private final String desc;
    private final String appIdConfigKey;

    WxPayScene(String code, String desc, String appIdConfigKey) {
        this.code = code;
        this.desc = desc;
        this.appIdConfigKey = appIdConfigKey;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public String getAppIdConfigKey() {
        return appIdConfigKey;
    }

    public static WxPayScene fromCode(String code) {
        if (StringUtils.isBlank(code)) {
            return MINIAPP;
        }
        for (WxPayScene scene : WxPayScene.values()) {
            if (Objects.equals(scene.code, code.trim().toLowerCase())) {
                return scene;
            }
        }
        throw new BizException("不支持的微信场景，仅支持 miniapp(小程序)、mp(公众号/微信内置浏览器)");
    }
}
