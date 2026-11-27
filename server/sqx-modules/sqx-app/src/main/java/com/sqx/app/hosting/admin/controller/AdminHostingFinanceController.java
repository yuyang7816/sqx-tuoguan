package com.sqx.app.hosting.admin.controller;

import com.sqx.app.hosting.admin.domain.vo.AdminPageVo;
import com.sqx.app.hosting.admin.service.AdminHostingFinanceService;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Map;

/**
 * 管理端托管财务中心接口，提供支付统计、充值记录与退款能力。
 */
@Tag(name = "管理端-托管财务", description = "托管财务中心")
@RestController
@RequestMapping(HostingConstant.HOSTING_ADMIN_PREFIX + "/finance")
public class AdminHostingFinanceController {

    @Resource
    private AdminHostingFinanceService adminHostingFinanceService;

    /**
     * 充值/支付统计
     */
    @Operation(summary = "支付统计")
    @GetMapping("payMoney")
    public Result<Map<String, Object>> payMoney(@RequestParam(required = false) Integer timeflag) {
        return Result.success(adminHostingFinanceService.payMoney(timeflag));
    }

    /**
     * 分页查询充值记录
     */
    @Operation(summary = "充值记录")
    @ApiResponse(content = @Content(schema = @Schema(implementation = AdminPageVo.class)))
    @GetMapping("selectUserRecharge")
    public Result<AdminPageVo> selectUserRecharge(@RequestParam(required = false) Long page,
                                                  @RequestParam(required = false) Long limit,
                                                  @RequestParam(required = false) String userName,
                                                  @RequestParam(required = false) String phone,
                                                  @RequestParam(required = false) String orderId,
                                                  @RequestParam(required = false) Integer state,
                                                  @RequestParam(required = false) String startTime,
                                                  @RequestParam(required = false) String endTime) {
        return Result.success(adminHostingFinanceService.selectUserRecharge(page, limit, userName, phone, orderId, state, startTime, endTime));
    }

    /**
     * 充值退款
     */
    @Operation(summary = "充值退款")
    @PostMapping("refundMoney")
    public Result<Void> refundMoney(@RequestParam Long payDetailsId,
                                    @RequestParam BigDecimal refundMoney) {
        adminHostingFinanceService.refundMoney(payDetailsId, refundMoney);
        return Result.success();
    }
}
