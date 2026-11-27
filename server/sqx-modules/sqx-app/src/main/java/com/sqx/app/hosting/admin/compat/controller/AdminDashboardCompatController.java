package com.sqx.app.hosting.admin.compat.controller;

import com.sqx.app.hosting.admin.compat.service.AdminHostingCompatService;
import com.sqx.common.core.domain.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 管理端数据看板兼容接口，对接老版 dashboard/* 路径。
 */
@Tag(name = "管理端兼容-看板", description = "legacy dashboard API")
@RestController
@RequestMapping("dashboard")
public class AdminDashboardCompatController {

    @Resource
    private AdminHostingCompatService adminHostingCompatService;

    /**
     * 工作台汇总数据
     */
    @Operation(summary = "看板概览")
    @GetMapping("summary")
    public Result<Map<String, Object>> summary() {
        return Result.success(adminHostingCompatService.dashboardSummary());
    }

    /**
     * 用户分析数据
     */
    @Operation(summary = "用户分析")
    @GetMapping("user-analysis")
    public Result<Map<String, Object>> userAnalysis(@RequestParam(required = false) Integer flag,
                                                    @RequestParam(required = false) String date) {
        return Result.success(adminHostingCompatService.dashboardUserAnalysis(flag, date));
    }

    /**
     * 学校分析数据
     */
    @Operation(summary = "学校分析")
    @GetMapping("school-analysis")
    public Result<List<Map<String, Object>>> schoolAnalysis(@RequestParam(required = false) Integer flag,
                                                            @RequestParam(required = false) String date) {
        return Result.success(adminHostingCompatService.dashboardSchoolAnalysis(flag, date));
    }

    /**
     * 支付分析数据
     */
    @Operation(summary = "支付分析")
    @GetMapping("payment-analysis")
    public Result<Map<String, Object>> paymentAnalysis(@RequestParam(required = false) Integer flag,
                                                       @RequestParam(required = false) String date) {
        return Result.success(adminHostingCompatService.dashboardPaymentAnalysis(flag, date));
    }

    /**
     * 订单增长趋势
     */
    @Operation(summary = "订单增长")
    @GetMapping("order-growth")
    public Result<Map<String, Object>> orderGrowth() {
        return Result.success(adminHostingCompatService.dashboardOrderGrowth());
    }

    /**
     * 用户增长趋势
     */
    @Operation(summary = "用户增长")
    @GetMapping("user-growth")
    public Result<Map<String, Object>> userGrowth() {
        return Result.success(adminHostingCompatService.dashboardUserGrowth());
    }

    /**
     * 运营概览 KPI
     */
    @Operation(summary = "运营概览")
    @GetMapping("operation-overview")
    public Result<Map<String, Object>> operationOverview(@RequestParam(required = false) Long campusId) {
        return Result.success(adminHostingCompatService.dashboardOperationOverview(campusId));
    }

    /**
     * 经营数据总览
     */
    @Operation(summary = "经营数据总览")
    @GetMapping("business-overview")
    public Result<Map<String, Object>> businessOverview(@RequestParam(required = false) Long campusId) {
        return Result.success(adminHostingCompatService.dashboardBusinessOverview(campusId));
    }

    /**
     * 趋势概览
     */
    @Operation(summary = "趋势概览")
    @GetMapping("trend-overview")
    public Result<Map<String, Object>> trendOverview(@RequestParam(required = false) String startDate,
                                                     @RequestParam(required = false) String endDate) {
        return Result.success(adminHostingCompatService.dashboardTrendOverview(startDate, endDate));
    }

    /**
     * 账单状态分布
     */
    @Operation(summary = "账单状态分布")
    @GetMapping("bill-status-distribution")
    public Result<List<Map<String, Object>>> billStatusDistribution() {
        return Result.success(adminHostingCompatService.dashboardBillStatusDistribution());
    }
}
