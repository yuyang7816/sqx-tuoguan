package com.sqx.app.hosting.admin.controller;

import com.sqx.app.hosting.admin.service.AdminHostingDashboardService;
import com.sqx.app.hosting.constants.HostingConstant;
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
 * 管理端托管数据看板接口，提供汇总与趋势分析数据。
 */
@Tag(name = "管理端-托管看板", description = "托管数据看板")
@RestController
@RequestMapping(HostingConstant.HOSTING_ADMIN_PREFIX + "/dashboard")
public class AdminHostingDashboardController {

    @Resource
    private AdminHostingDashboardService adminHostingDashboardService;

    /**
     * 工作台汇总数据
     */
    @Operation(summary = "看板概览")
    @GetMapping("summary")
    public Result<List<Object[]>> summary() {
        return Result.success(adminHostingDashboardService.summary());
    }

    /**
     * 用户分析数据
     */
    @Operation(summary = "用户分析")
    @GetMapping("user-analysis")
    public Result<List<Object[]>> userAnalysis(@RequestParam(required = false) Integer flag,
                                               @RequestParam(required = false) String date) {
        return Result.success(adminHostingDashboardService.userAnalysis(flag, date));
    }

    /**
     * 学校分析数据
     */
    @Operation(summary = "学校分析")
    @GetMapping("school-analysis")
    public Result<List<Map<String, Object>>> schoolAnalysis(@RequestParam(required = false) Integer flag,
                                                            @RequestParam(required = false) String date) {
        return Result.success(adminHostingDashboardService.schoolAnalysis(flag, date));
    }

    /**
     * 支付分析数据
     */
    @Operation(summary = "支付分析")
    @GetMapping("payment-analysis")
    public Result<List<Object[]>> paymentAnalysis(@RequestParam(required = false) Integer flag,
                                                    @RequestParam(required = false) String date) {
        return Result.success(adminHostingDashboardService.paymentAnalysis(flag, date));
    }

    /**
     * 订单增长趋势
     */
    @Operation(summary = "订单增长")
    @GetMapping("order-growth")
    public Result<Map<String, Object>> orderGrowth() {
        return Result.success(adminHostingDashboardService.orderGrowth());
    }

    /**
     * 用户增长趋势
     */
    @Operation(summary = "用户增长")
    @GetMapping("user-growth")
    public Result<Map<String, Object>> userGrowth() {
        return Result.success(adminHostingDashboardService.userGrowth());
    }

    /**
     * 运营概览 KPI
     */
    @Operation(summary = "运营概览")
    @GetMapping("operation-overview")
    public Result<Map<String, Object>> operationOverview(@RequestParam(required = false) Long campusId) {
        return Result.success(adminHostingDashboardService.operationOverview(campusId));
    }

    /**
     * 经营数据总览
     */
    @Operation(summary = "经营数据总览")
    @GetMapping("business-overview")
    public Result<Map<String, Object>> businessOverview(@RequestParam(required = false) Long campusId) {
        return Result.success(adminHostingDashboardService.businessOverview(campusId));
    }

    /**
     * 趋势概览
     */
    @Operation(summary = "趋势概览")
    @GetMapping("trend-overview")
    public Result<Map<String, Object>> trendOverview(@RequestParam(required = false) String startDate,
                                                     @RequestParam(required = false) String endDate) {
        return Result.success(adminHostingDashboardService.trendOverview(startDate, endDate));
    }

    /**
     * 账单状态分布
     */
    @Operation(summary = "账单状态分布")
    @GetMapping("bill-status-distribution")
    public Result<List<Map<String, Object>>> billStatusDistribution() {
        return Result.success(adminHostingDashboardService.billStatusDistribution());
    }
}
