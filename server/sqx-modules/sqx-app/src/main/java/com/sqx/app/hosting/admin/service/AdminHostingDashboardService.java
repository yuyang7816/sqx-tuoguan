package com.sqx.app.hosting.admin.service;

import java.util.List;
import java.util.Map;



/**
 * Admin Hosting Dashboard Service 服务接口。
 */
public interface AdminHostingDashboardService {

    List<Object[]> summary();

    List<Object[]> userAnalysis(Integer flag, String date);

    List<Map<String, Object>> schoolAnalysis(Integer flag, String date);

    List<Object[]> paymentAnalysis(Integer flag, String date);

    Map<String, Object> orderGrowth();

    Map<String, Object> userGrowth();

    /**
     * 运营概览 KPI（今日/可选校区）。
     */
    Map<String, Object> operationOverview(Long campusId);

    /**
     * 经营数据总览（顶部 4 主 KPI + 待办聚合）。
     */
    Map<String, Object> businessOverview(Long campusId);

    /**
     * 趋势概览（订单数/金额/用户增长/收入），按日起止。
     */
    Map<String, Object> trendOverview(String startDate, String endDate);

    /**
     * 账单状态分布（当前库存口径）。
     */
    List<Map<String, Object>> billStatusDistribution();
}
