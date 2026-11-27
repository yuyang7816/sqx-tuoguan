package com.sqx.app.hosting.admin.service.impl;

import com.sqx.app.hosting.admin.domain.bo.AdminRenewPaymentBo;
import com.sqx.app.hosting.admin.domain.vo.AdminRenewPaymentVo;
import com.sqx.app.hosting.admin.service.AdminRenewPaymentService;
import com.sqx.app.hosting.admin.utils.AdminHostingPermissionHelper;
import com.sqx.app.hosting.db.service.IStudentProfileService;
import com.sqx.app.hosting.domain.entity.BillOrder;
import com.sqx.app.hosting.domain.entity.StudentProfile;
import com.sqx.app.hosting.payment.service.HostingRenewalBillService;
import com.sqx.common.core.exception.BizException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

/**
 * 管理端续费账单录入实现。
 */
@Service
public class AdminRenewPaymentServiceImpl implements AdminRenewPaymentService {

    @Resource
    private IStudentProfileService studentProfileService;
    @Resource
    private HostingRenewalBillService hostingRenewalBillService;
    @Resource
    private AdminHostingPermissionHelper adminHostingPermissionHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminRenewPaymentVo recordRenewPayment(AdminRenewPaymentBo bo) {
        StudentProfile student = studentProfileService.getById(bo.getStudentId());
        if (student == null) {
            throw new BizException("学员不存在");
        }
        adminHostingPermissionHelper.validateCampusAccess(student.getCampusId());

        BillOrder bill = hostingRenewalBillService.recordRenewalBill(
                bo.getStudentId(),
                bo.getPackageId(),
                bo.getAmount(),
                bo.getDiscountAmount(),
                bo.getActualAmount(),
                bo.getServiceStartDate(),
                bo.getServiceEndDate(),
                bo.getTitle(),
                bo.getDeadline());

        AdminRenewPaymentVo vo = new AdminRenewPaymentVo();
        vo.setBillId(bill.getId());
        vo.setBillNo(bill.getBillNo());
        vo.setStudentId(bill.getStudentId());
        vo.setParentUserId(bill.getParentUserId());
        return vo;
    }
}
