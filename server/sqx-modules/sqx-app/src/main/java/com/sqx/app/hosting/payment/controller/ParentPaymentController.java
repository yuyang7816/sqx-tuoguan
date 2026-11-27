package com.sqx.app.hosting.payment.controller;

import com.sqx.app.base.auth.auth.annotation.Login;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.bo.BillInfoBo;
import com.sqx.app.hosting.domain.bo.BillPageBo;
import com.sqx.app.hosting.domain.bo.ParentSelfRenewBo;
import com.sqx.app.hosting.domain.bo.StudentInfoBo;
import com.sqx.app.hosting.domain.vo.BillVo;
import com.sqx.app.hosting.domain.vo.PackageDetailVo;
import com.sqx.app.hosting.domain.vo.ParentPaymentBillsVo;
import com.sqx.app.hosting.domain.vo.ParentSelfRenewVo;
import com.sqx.app.hosting.payment.service.ParentPaymentService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * 家长端缴费中心接口，查询账单列表与详情。
 */
@Tag(name = "托管-家长缴费", description = "家长端缴费中心")
@RestController
@RequestMapping(HostingConstant.HOSTING_PARENT_PREFIX + "/payment")
public class ParentPaymentController {

    @Resource
    private ParentPaymentService parentPaymentService;

    /**
     * 缴费中心：汇总统计、未缴账单与历史记录
     */
    @Operation(summary = "缴费中心")
    @Login
    @PostMapping("bills")
    public Result<ParentPaymentBillsVo> bills(@RequestBody @Validated BillPageBo bo) {
        return Result.success(parentPaymentService.list(bo));
    }

    /**
     * 查询账单详情
     */
    @Operation(summary = "账单详情")
    @Login
    @PostMapping("detail")
    public Result<BillVo> detail(@RequestBody @Validated BillInfoBo bo) {
        return Result.success(parentPaymentService.detail(bo));
    }

    /**
     * 自助续费：查询可选套餐列表（含首次开通）
     */
    @Operation(summary = "可选套餐（首次开通/续费）")
    @Login
    @PostMapping("renew/packages")
    public Result<java.util.List<PackageDetailVo>> renewPackages(@RequestBody @Validated StudentInfoBo bo) {
        return Result.success(parentPaymentService.listRenewPackages(bo));
    }

    /**
     * 自助选套餐：无合约时首次开通下单，已开通后为续费下单
     */
    @Operation(summary = "自助选套餐下单（首次开通/续费）")
    @Login
    @PostMapping("renew/create")
    public Result<ParentSelfRenewVo> selfRenew(@RequestBody @Validated ParentSelfRenewBo bo) {
        return Result.success(parentPaymentService.selfRenew(bo));
    }
}
