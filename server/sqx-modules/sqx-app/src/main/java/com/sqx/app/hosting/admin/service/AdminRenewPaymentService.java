package com.sqx.app.hosting.admin.service;

import com.sqx.app.hosting.admin.domain.bo.AdminRenewPaymentBo;
import com.sqx.app.hosting.admin.domain.vo.AdminRenewPaymentVo;

/**
 * 管理端续费账单录入服务。
 */
public interface AdminRenewPaymentService {

    /**
     * 录入续费待缴账单，家长在 App 缴费中心在线支付。
     */
    AdminRenewPaymentVo recordRenewPayment(AdminRenewPaymentBo bo);
}
