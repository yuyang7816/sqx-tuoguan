package com.sqx.app.hosting.payment.service;

import com.sqx.app.hosting.domain.bo.HostingPayCreateBo;
import com.sqx.app.hosting.domain.bo.HostingPayResultBo;
import com.sqx.app.hosting.domain.vo.HostingPayResultVo;



/**
 * Hosting Payment Service 服务接口。
 */
public interface HostingPaymentService {

    String createPay(HostingPayCreateBo bo);

    HostingPayResultVo queryResult(HostingPayResultBo bo);
}
