package com.sqx.common.pay.enums;

import com.sqx.common.core.exception.BizException;
import org.apache.commons.lang3.StringUtils;

import java.util.Objects;

/**
 * 支付渠道。
 *
 * <p>接口传参请使用 {@link #getCode()} 返回值：</p>
 * <ul>
 *   <li>{@code ali}：支付宝</li>
 *   <li>{@code wx}：微信支付</li>
 *   <li>{@code wallet}：零钱（余额支付，测试用，可由 sys_config 关闭）</li>
 * </ul>
 * <p>兼容别名：{@code alipay}、{@code wechat}、{@code balance}。</p>
 */
public enum PayChannel {
    /**
     * 支付宝
     */
    ALI("ali", "支付宝"),

    /**
     * 微信支付
     */
    WX("wx", "微信支付"),

    /**
     * 零钱（用户钱包余额），测试渠道，正式环境可通过配置关闭
     */
    WALLET("wallet", "零钱"),
    ;

    private final String code;
    private final String desc;

    PayChannel(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    /**
     * 兼容历史代码，与 {@link #getCode()} 相同。
     */
    public String getValue() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static PayChannel fromCode(String code) {
        if (StringUtils.isBlank(code)) {
            throw new BizException("支付渠道不能为空");
        }
        String normalized = code.trim().toLowerCase();
        if (Objects.equals("alipay", normalized)) {
            normalized = ALI.code;
        }
        if (Objects.equals("wechat", normalized)) {
            normalized = WX.code;
        }
        if (Objects.equals("balance", normalized) || Objects.equals("零钱", normalized)) {
            normalized = WALLET.code;
        }
        for (PayChannel channel : PayChannel.values()) {
            if (Objects.equals(channel.code, normalized)) {
                return channel;
            }
        }
        throw new BizException("不支持的支付渠道，仅支持 ali(支付宝)、wx(微信支付)、wallet(零钱)");
    }
}
