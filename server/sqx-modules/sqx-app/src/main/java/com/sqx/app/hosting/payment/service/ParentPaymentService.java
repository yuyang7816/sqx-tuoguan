package com.sqx.app.hosting.payment.service;

import com.sqx.app.hosting.domain.bo.BillInfoBo;
import com.sqx.app.hosting.domain.bo.BillPageBo;
import com.sqx.app.hosting.domain.bo.ParentSelfRenewBo;
import com.sqx.app.hosting.domain.bo.StudentInfoBo;
import com.sqx.app.hosting.domain.vo.BillVo;
import com.sqx.app.hosting.domain.vo.PackageDetailVo;
import com.sqx.app.hosting.domain.vo.ParentPaymentBillsVo;
import com.sqx.app.hosting.domain.vo.ParentSelfRenewVo;

import java.util.List;



/**
 * Parent Payment Service 服务接口。
 */
public interface ParentPaymentService {

    ParentPaymentBillsVo list(BillPageBo bo);

    BillVo detail(BillInfoBo bo);

    List<PackageDetailVo> listRenewPackages(StudentInfoBo bo);

    ParentSelfRenewVo selfRenew(ParentSelfRenewBo bo);
}
