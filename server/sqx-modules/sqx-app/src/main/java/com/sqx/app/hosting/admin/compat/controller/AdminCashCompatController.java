package com.sqx.app.hosting.admin.compat.controller;

import com.sqx.app.hosting.admin.compat.domain.vo.AdminCompatPageVo;
import com.sqx.app.hosting.admin.compat.service.AdminHostingCompatService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Map;

/**
 * 管理端财务中心兼容接口，对接老版 cash/* 路径。
 */
@Tag(name = "管理端兼容-财务", description = "legacy cash API")
@RestController
@RequestMapping("cash")
public class AdminCashCompatController {

    @Resource
    private AdminHostingCompatService adminHostingCompatService;

    /**
     * 充值/支付统计
     */
    @Operation(summary = "支付统计")
    @GetMapping("payMoney")
    public Result<Map<String, Object>> payMoney(@RequestParam(required = false) String time,
                                                @RequestParam(required = false) Integer flag) {
        return Result.success(adminHostingCompatService.payMoney(time, flag));
    }

    /**
     * 分页查询充值记录
     */
    @Operation(summary = "充值记录")
    @ApiResponse(content = @Content(schema = @Schema(implementation = AdminCompatPageVo.class)))
    @GetMapping("selectUserRecharge")
    public Result<AdminCompatPageVo> selectUserRecharge(@RequestParam(required = false) Long page,
                                                        @RequestParam(required = false) Long limit,
                                                        @RequestParam(required = false) Integer state,
                                                        @RequestParam(required = false) String startTime,
                                                        @RequestParam(required = false) String endTime,
                                                        @RequestParam(required = false) String userName,
                                                        @RequestParam(required = false) String phone,
                                                        @RequestParam(required = false) String orderId) {
        return Result.success(adminHostingCompatService.selectUserRecharge(page, limit, state, startTime, endTime, userName, phone, orderId));
    }

    /**
     * 按用户查询充值记录
     */
    @Operation(summary = "用户充值记录")
    @ApiResponse(content = @Content(schema = @Schema(implementation = AdminCompatPageVo.class)))
    @GetMapping("selectUserRechargeByUserId")
    public Result<AdminCompatPageVo> selectUserRechargeByUserId(@RequestParam Long userId,
                                                                @RequestParam(required = false) Long page,
                                                                @RequestParam(required = false) Long limit,
                                                                @RequestParam(required = false) String startTime,
                                                                @RequestParam(required = false) String endTime) {
        return Result.success(adminHostingCompatService.selectUserRechargeByUserId(userId, page, limit, startTime, endTime));
    }

    /**
     * 充值退款
     */
    @Operation(summary = "充值退款")
    @PostMapping("refundMoney")
    public Result<Void> refundMoney(@RequestParam Long payDetailsId,
                                    @RequestParam BigDecimal refundMoney) {
        adminHostingCompatService.refundMoney(payDetailsId, refundMoney);
        return Result.success();
    }

    /**
     * 发送系统消息
     */
    @Operation(summary = "发送系统消息")
    @GetMapping("sendMsg")
    public Result<Map<String, Object>> sendMsg() {
        return Result.success(adminHostingCompatService.sendMsg());
    }
}
