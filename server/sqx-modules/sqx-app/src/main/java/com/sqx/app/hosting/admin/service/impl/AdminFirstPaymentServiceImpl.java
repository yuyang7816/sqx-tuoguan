package com.sqx.app.hosting.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.app.hosting.admin.domain.bo.AdminFirstPaymentBo;
import com.sqx.app.hosting.admin.domain.vo.AdminFirstPaymentVo;
import com.sqx.app.hosting.admin.service.AdminFirstPaymentService;
import com.sqx.app.hosting.admin.utils.AdminHostingPermissionHelper;
import com.sqx.app.hosting.auth.service.HostingAccountService;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.enums.BillStatus;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.core.utils.GenUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 管理端首次缴费录入实现。
 */
@Service
public class AdminFirstPaymentServiceImpl implements AdminFirstPaymentService {

    private static final String FEE_TYPE_FIRST = "首次缴费";
    private static final int CONTRACT_ACTIVE = 2;

    @Resource
    private IStudentProfileService studentProfileService;
    @Resource
    private IServiceProjectService serviceProjectService;
    @Resource
    private IBillOrderService billOrderService;
    @Resource
    private IBillItemService billItemService;
    @Resource
    private IStudentContractService studentContractService;
    @Resource
    private HostingAccountService hostingAccountService;
    @Resource
    private AdminHostingPermissionHelper adminHostingPermissionHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminFirstPaymentVo recordFirstPayment(AdminFirstPaymentBo bo) {
        StudentProfile student = studentProfileService.getById(bo.getStudentId());
        if (student == null) {
            throw new BizException("学员不存在");
        }
        adminHostingPermissionHelper.validateCampusAccess(student.getCampusId());

        ServiceProject project = serviceProjectService.getById(bo.getPackageId());
        if (project == null || !Objects.equals(project.getStatus(), 1)) {
            throw new BizException("套餐不存在或已停用");
        }
        if (student.getInstitutionId() != null
                && !Objects.equals(student.getInstitutionId(), project.getInstitutionId())) {
            throw new BizException("套餐与学员不属于同一机构");
        }

        if (bo.getServiceEndDate().isBefore(bo.getServiceStartDate())) {
            throw new BizException("服务结束日期不能早于开始日期");
        }

        validateNoActiveFirstPayment(student.getId());

        BigDecimal amount = defaultAmount(bo.getAmount());
        BigDecimal discount = defaultAmount(bo.getDiscountAmount());
        BigDecimal actual = defaultAmount(bo.getActualAmount());
        if (discount.compareTo(amount) > 0) {
            throw new BizException("优惠金额不能大于应付金额");
        }
        BigDecimal expectedActual = amount.subtract(discount);
        if (expectedActual.compareTo(BigDecimal.ZERO) < 0) {
            expectedActual = BigDecimal.ZERO;
        }
        if (actual.compareTo(expectedActual) != 0) {
            throw new BizException("实付金额与应付减优惠不一致");
        }

        String parentPhone = StringUtils.trim(bo.getParentPhone());
        hostingAccountService.syncStudentPrimaryParent(
                student.getId(),
                parentPhone,
                bo.getParentName(),
                StringUtils.defaultIfBlank(bo.getParentRelation(), "监护人"),
                bo.getParentAvatar());
        Long parentUserId = hostingAccountService.ensureParentAccount(
                parentPhone,
                bo.getParentName(),
                StringUtils.defaultIfBlank(bo.getParentRelation(), "监护人"),
                bo.getParentAvatar());

        LocalDateTime payTime = bo.getPayTime() == null ? LocalDateTime.now() : bo.getPayTime();
        BillOrder bill = new BillOrder();
        bill.setBillNo("HB" + GenUtil.genOrderNo());
        bill.setStudentId(student.getId());
        bill.setParentUserId(parentUserId);
        bill.setInstitutionId(student.getInstitutionId());
        bill.setCampusId(student.getCampusId());
        bill.setFeeType(FEE_TYPE_FIRST);
        bill.setPackageId(project.getId());
        bill.setBillPeriod(bo.getServiceStartDate() + "~" + bo.getServiceEndDate());
        bill.setTitle(StringUtils.defaultIfBlank(bo.getTitle(), project.getProjectName()));
        bill.setAmount(amount);
        bill.setDiscountAmount(discount);
        bill.setActualAmount(actual);
        bill.setStatus(BillStatus.PAID.getCode());
        bill.setPayTime(payTime);
        bill.setPayChannel(StringUtils.defaultIfBlank(bo.getPayChannel(), "线下收款"));
        billOrderService.save(bill);

        BillItem item = new BillItem();
        item.setBillId(bill.getId());
        item.setItemName(project.getProjectName());
        item.setAmount(amount);
        item.setRemark(StringUtils.defaultIfBlank(project.getDescription(), project.getProjectName()));
        billItemService.save(item);

        StudentContract contract = studentContractService.getOne(new LambdaQueryWrapper<StudentContract>()
                .eq(StudentContract::getStudentId, student.getId())
                .last("limit 1"));
        if (contract == null) {
            contract = new StudentContract();
            contract.setStudentId(student.getId());
        }
        contract.setPackageId(project.getId());
        contract.setBillId(bill.getId());
        contract.setDiscountAmount(discount);
        contract.setStatus(CONTRACT_ACTIVE);
        contract.setStartDate(bo.getServiceStartDate());
        contract.setExpireDate(bo.getServiceEndDate());
        if (contract.getId() == null) {
            studentContractService.save(contract);
        } else {
            studentContractService.updateById(contract);
        }

        student.setPackageName(project.getProjectName());
        student.setContractExpire(bo.getServiceEndDate());
        studentProfileService.updateById(student);

        hostingAccountService.enableParentLogin(parentUserId);

        AdminFirstPaymentVo vo = new AdminFirstPaymentVo();
        vo.setBillId(bill.getId());
        vo.setBillNo(bill.getBillNo());
        vo.setContractId(contract.getId());
        vo.setParentUserId(parentUserId);
        vo.setStudentId(student.getId());
        return vo;
    }

    private void validateNoActiveFirstPayment(Long studentId) {
        StudentContract contract = studentContractService.getOne(new LambdaQueryWrapper<StudentContract>()
                .eq(StudentContract::getStudentId, studentId)
                .last("limit 1"));
        if (contract == null) {
            return;
        }
        if (CONTRACT_ACTIVE == contract.getStatus()
                && contract.getExpireDate() != null
                && !contract.getExpireDate().isBefore(LocalDate.now())) {
            throw new BizException("该学员已有有效托管合约，无需重复录入首次缴费");
        }
        long paidFirstCount = billOrderService.count(new LambdaQueryWrapper<BillOrder>()
                .eq(BillOrder::getStudentId, studentId)
                .eq(BillOrder::getFeeType, FEE_TYPE_FIRST)
                .eq(BillOrder::getStatus, BillStatus.PAID.getCode()));
        if (paidFirstCount > 0 && CONTRACT_ACTIVE == contract.getStatus()) {
            throw new BizException("该学员已完成首次缴费录入");
        }
    }

    private BigDecimal defaultAmount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
