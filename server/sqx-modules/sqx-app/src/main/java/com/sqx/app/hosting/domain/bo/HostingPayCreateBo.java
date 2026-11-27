package com.sqx.app.hosting.domain.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;



/**
 * 托管账单发起支付入参。
 *
 * <p><b>channel 支付渠道（必填）</b></p>
 * <ul>
 *   <li>{@code ali}：支付宝（兼容别名 {@code alipay}）</li>
 *   <li>{@code wx}：微信支付（兼容别名 {@code wechat}）</li>
 *   <li>{@code wallet}：零钱余额支付（测试用，sys_config.pay_wallet_enabled=0 可关闭）</li>
 * </ul>
 *
 * <p><b>tradeType 交易类型（必填）</b></p>
 * <ul>
 *   <li>{@code APP}：原生 App 支付（App 微信 / App 支付宝）</li>
 *   <li>{@code H5}：手机浏览器 H5 支付（支付宝 H5；微信外部浏览器 H5）</li>
 *   <li>{@code JSAPI}：公众号/小程序/微信内置浏览器支付（微信专用，需 openId）</li>
 * </ul>
 *
 * <p><b>推荐组合</b></p>
 * <ul>
 *   <li>App 微信支付：{@code channel=wx, tradeType=APP}</li>
 *   <li>App 支付宝：{@code channel=ali, tradeType=APP}</li>
 *   <li>H5 支付宝：{@code channel=ali, tradeType=H5, redirectUri=支付完成回跳地址}</li>
 *   <li>微信内置浏览器：{@code channel=wx, tradeType=JSAPI, wxScene=mp, openId=公众号openId}</li>
 *   <li>微信小程序：{@code channel=wx, tradeType=JSAPI, wxScene=miniapp, openId=小程序openId}</li>
 *   <li>零钱支付：{@code channel=wallet, tradeType=APP}（各端均可，同步扣款）</li>
 * </ul>
 */
@Data
public class HostingPayCreateBo {
    @NotNull
    @Schema(description = "账单ID", requiredMode = Schema.RequiredMode.REQUIRED, example = "10001")
    private Long billId;

    @NotBlank
    @Schema(description = "支付渠道：ali=支付宝，wx=微信支付，wallet=零钱（兼容 alipay/wechat/balance）",
            requiredMode = Schema.RequiredMode.REQUIRED, example = "wx")
    private String channel;

    @NotBlank
    @Schema(description = "交易类型：APP=App支付，H5=浏览器H5，JSAPI=微信内置/小程序支付",
            requiredMode = Schema.RequiredMode.REQUIRED, example = "JSAPI")
    private String tradeType;

    @Schema(description = "支付成功后前端回跳地址；支付宝 H5 必填，其余场景可不传",
            example = "https://example.com/payment/result")
    private String redirectUri;

    @Schema(description = "微信用户 openId；channel=wx 且 tradeType=JSAPI 时必填",
            example = "o6_bmjrPTlm6_2sgVt7hMZOPfL2M")
    private String openId;

    @Schema(description = "微信 JSAPI 场景：miniapp=微信小程序(默认)，mp=公众号/微信内置浏览器",
            example = "miniapp", defaultValue = "miniapp")
    private String wxScene;
}
