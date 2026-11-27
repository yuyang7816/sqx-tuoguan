package com.sqx.app.hosting.admin.controller;

import com.sqx.app.hosting.admin.domain.bo.AdminFirstPaymentBo;
import com.sqx.app.hosting.admin.domain.bo.AdminRenewPaymentBo;
import com.sqx.app.hosting.admin.domain.vo.AdminFirstPaymentVo;
import com.sqx.app.hosting.admin.domain.vo.AdminRenewPaymentVo;
import com.sqx.app.hosting.admin.service.AdminFirstPaymentService;
import com.sqx.app.hosting.admin.service.AdminRenewPaymentService;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;

/**
 * 管理端首次缴费录入接口。
 */
@Tag(name = "管理端-缴费录入", description = "首次缴费与续费账单录入")
@RestController
@RequestMapping(HostingConstant.HOSTING_ADMIN_PREFIX + "/payment")
public class AdminFirstPaymentController {

    @Resource
    private AdminFirstPaymentService adminFirstPaymentService;
    @Resource
    private AdminRenewPaymentService adminRenewPaymentService;

    /**
     * 录入线下首次缴费：生成已支付账单与托管合约，并开通家长登录资格。
     */
    @Operation(summary = "首次缴费录入")
    @PostMapping("first-entry")
    public Result<AdminFirstPaymentVo> firstEntry(@RequestBody @Validated AdminFirstPaymentBo bo) {
        return Result.success(adminFirstPaymentService.recordFirstPayment(bo));
    }

    /**
     * 录入续费待缴账单：家长在 App 缴费中心在线支付，支付成功后延长托管合约。
     */
    @Operation(summary = "续费账单录入")
    @PostMapping("renew-entry")
    public Result<AdminRenewPaymentVo> renewEntry(@RequestBody @Validated AdminRenewPaymentBo bo) {
        return Result.success(adminRenewPaymentService.recordRenewPayment(bo));
    }
}
