package com.sqx.common.pay.enums;

import com.sqx.common.core.exception.BizException;
import org.apache.commons.lang3.StringUtils;

import java.util.Objects;

/**
 * 支付交易类型，与第三方支付平台 tradeType 对应。
 */
public enum PayTradeType {

    /**
     * 公众号/小程序/微信内置浏览器支付（需 openId）
     */
    JSAPI("JSAPI", "公众号/小程序/微信内置浏览器支付"),

    /**
     * 扫码支付（PC 场景，当前托管缴费未使用）
     */
    NATIVE("NATIVE", "扫码支付"),

    /**
     * 原生 App 支付
     */
    APP("APP", "App 支付"),

    /**
     * 手机浏览器 H5 支付（支付宝 H5；微信外部浏览器 H5）
     */
    H5("H5", "H5 支付"),
    ;

    private final String code;
    private final String desc;

    PayTradeType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static PayTradeType fromCode(String code) {
        if (StringUtils.isBlank(code)) {
            throw new BizException("交易类型不能为空");
        }
        for (PayTradeType tradeType : PayTradeType.values()) {
            if (Objects.equals(tradeType.code, code.trim())) {
                return tradeType;
            }
        }
        throw new BizException("不支持的交易类型，仅支持 JSAPI、APP、H5、NATIVE");
    }
}
