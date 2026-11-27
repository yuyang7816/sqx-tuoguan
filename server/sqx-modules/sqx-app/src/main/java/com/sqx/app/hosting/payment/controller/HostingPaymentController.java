package com.sqx.app.hosting.payment.controller;

import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.bo.HostingPayCreateBo;
import com.sqx.app.hosting.domain.bo.HostingPayResultBo;
import com.sqx.app.hosting.domain.vo.HostingPayResultVo;
import com.sqx.app.hosting.payment.service.HostingPaymentService;
import com.sqx.common.core.domain.Result;
import com.sqx.common.pay.constants.PayConstant;
import com.sqx.common.redis.utils.ConfigUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 托管账单支付接口，家长发起支付下单。
 */
@Tag(name = "托管-支付", description = "托管账单支付")
@RestController
@RequestMapping(HostingConstant.HOSTING_PAYMENT_PREFIX)
public class HostingPaymentController {

    @Resource
    private HostingPaymentService hostingPaymentService;

    /**
     * 发起托管账单支付
     */
    @Operation(summary = "创建支付")
    @Login
    @PostMapping("create")
    public Result<String> create(@RequestBody @Validated HostingPayCreateBo bo) {
        return Result.success(hostingPaymentService.createPay(bo));
    }

    /**
     * 查询支付结果（轮询账单/支付单状态）
     */
    @Operation(summary = "支付结果查询")
    @Login
    @PostMapping("result")
    public Result<HostingPayResultVo> result(@RequestBody @Validated HostingPayResultBo bo) {
        return Result.success(hostingPaymentService.queryResult(bo));
    }

    /**
     * 零钱支付是否开启（测试开关，正式环境关闭后前端可隐藏入口）
     */
    @Operation(summary = "零钱支付开关")
    @Login
    @GetMapping("walletEnabled")
    public Result<Boolean> walletEnabled() {
        String value = ConfigUtil.getConfigValueOrDefault(PayConstant.Wallet.ENABLED);
        boolean enabled = "1".equals(value) || "true".equalsIgnoreCase(value);
        return Result.success(enabled);
    }
}
