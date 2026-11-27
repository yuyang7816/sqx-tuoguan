package com.sqx.app.hosting.admin.service;

import com.sqx.app.hosting.admin.domain.bo.AdminFirstPaymentBo;
import com.sqx.app.hosting.admin.domain.vo.AdminFirstPaymentVo;

/**
 * 管理端首次缴费录入服务。
 */
public interface AdminFirstPaymentService {

    /**
     * 录入线下首次缴费：写入账单、托管合约，并开通家长登录资格。
     */
    AdminFirstPaymentVo recordFirstPayment(AdminFirstPaymentBo bo);
}
