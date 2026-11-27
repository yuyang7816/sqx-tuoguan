package com.sqx.app.hosting.admin.service;

import com.sqx.app.hosting.admin.domain.vo.AdminPageVo;

import java.util.Map;



/**
 * Admin Hosting Finance Service 服务接口。
 */
public interface AdminHostingFinanceService {

    Map<String, Object> payMoney(Integer timeflag);

    AdminPageVo selectUserRecharge(Long page, Long limit, String userName, String phone, String orderId, Integer state, String startTime, String endTime);

    void refundMoney(Long payDetailsId, java.math.BigDecimal refundMoney);
}
