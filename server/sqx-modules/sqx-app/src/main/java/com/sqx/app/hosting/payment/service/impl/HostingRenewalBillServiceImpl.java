package com.sqx.app.hosting.payment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.enums.BillStatus;
import com.sqx.app.hosting.payment.service.HostingRenewalBillService;
import com.sqx.app.hosting.domain.vo.PackageDetailVo;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.core.utils.GenUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 续费账单创建实现。
 */
@Service
public class HostingRenewalBillServiceImpl implements HostingRenewalBillService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final int CONTRACT_PENDING = 1;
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
    private IStudentParentRelationService studentParentRelationService;
    @Resource
    private HostingContextHelper hostingContextHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BillOrder recordRenewalBill(Long studentId, Long packageId, BigDecimal amount, BigDecimal discountAmount,
                                       BigDecimal actualAmount, LocalDate serviceStartDate, LocalDate serviceEndDate,
                                       String title, LocalDateTime deadline) {
        StudentProfile student = requireStudent(studentId);
        ServiceProject project = requirePackage(packageId, student.getInstitutionId());
        StudentContract contract = requireRenewableContract(studentId);
        validateServicePeriod(serviceStartDate, serviceEndDate, contract);
        validateAmounts(amount, discountAmount, actualAmount);
        validateNoDuplicatePendingRenewal(studentId);

        Long parentUserId = requireParentUserId(studentId);
        return createPendingRenewalBill(student, project, parentUserId, amount, discountAmount, actualAmount,
                serviceStartDate, serviceEndDate, title, deadline);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean generateAutoRenewalBill(StudentContract contract, int leadDays) {
        if (contract == null || contract.getStudentId() == null || contract.getExpireDate() == null) {
            return false;
        }
        if (!Objects.equals(CONTRACT_ACTIVE, contract.getStatus())) {
            return false;
        }
        LocalDate today = LocalDate.now();
        LocalDate latest = today.plusDays(Math.max(leadDays, 1));
        if (contract.getExpireDate().isBefore(today) || contract.getExpireDate().isAfter(latest)) {
            return false;
        }
        if (hasPendingRenewalBill(contract.getStudentId())) {
            return false;
        }

        StudentProfile student = studentProfileService.getById(contract.getStudentId());
        if (student == null) {
            return false;
        }
        Long packageId = contract.getPackageId();
        if (packageId == null) {
            return false;
        }
        ServiceProject project = serviceProjectService.getById(packageId);
        if (project == null || !Objects.equals(project.getStatus(), 1)) {
            return false;
        }
        Long parentUserId = resolveParentUserId(contract.getStudentId());
        if (parentUserId == null) {
            return false;
        }

        LocalDate serviceStart = contract.getExpireDate().plusDays(1);
        int durationDays = project.getDurationDays() == null ? 180 : project.getDurationDays();
        LocalDate serviceEnd = serviceStart.plusDays(Math.max(durationDays, 1) - 1L);

        BigDecimal amount = defaultAmount(project.getProjectPrice());
        BigDecimal discount = defaultAmount(contract.getDiscountAmount());
        BigDecimal actual = calcActualAmount(amount, discount);

        createPendingRenewalBill(student, project, parentUserId, amount, discount, actual,
                serviceStart, serviceEnd, project.getProjectName() + "（续费）",
                contract.getExpireDate().atTime(23, 59, 59));
        return true;
    }

    @Override
    public List<PackageDetailVo> listParentRenewPackages(Long parentUserId, Long studentId) {
        validateParentStudent(parentUserId, studentId);
        StudentProfile student = requireStudent(studentId);
        if (student.getInstitutionId() == null) {
            return Collections.emptyList();
        }
        List<ServiceProject> projects = serviceProjectService.list(new LambdaQueryWrapper<ServiceProject>()
                .eq(ServiceProject::getInstitutionId, student.getInstitutionId())
                .eq(ServiceProject::getStatus, 1)
                .orderByDesc(ServiceProject::getId));
        return projects.stream().map(this::toPackageDetailVo).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BillOrder createParentSelfRenewBill(Long parentUserId, Long studentId, Long packageId) {
        validateParentStudent(parentUserId, studentId);
        if (!Objects.equals(parentUserId, requireParentUserId(studentId))) {
            throw new BizException("无权为该学员选购套餐");
        }
        StudentProfile student = requireStudent(studentId);
        ServiceProject project = requirePackage(packageId, student.getInstitutionId());

        StudentContract contract = studentContractService.getOne(new LambdaQueryWrapper<StudentContract>()
                .eq(StudentContract::getStudentId, studentId)
                .last("limit 1"));
        boolean firstActivate = !hasCompletedFirstPayment(studentId, contract);
        if (firstActivate) {
            BillOrder pendingFirst = findPendingFirstBill(studentId);
            if (pendingFirst != null) {
                return pendingFirst;
            }
            return createParentFirstActivateBill(student, project, parentUserId, contract);
        }

        BillOrder pending = findPendingRenewalBill(studentId);
        if (pending != null) {
            return pending;
        }

        BigDecimal amount = defaultAmount(project.getProjectPrice());
        BigDecimal discount = contract.getDiscountAmount() == null ? BigDecimal.ZERO : contract.getDiscountAmount();
        BigDecimal actual = calcActualAmount(amount, discount);

        LocalDate serviceStart = resolveSelfRenewStartDate(contract);
        int durationDays = project.getDurationDays() == null ? 180 : project.getDurationDays();
        LocalDate serviceEnd = serviceStart.plusDays(Math.max(durationDays, 1) - 1L);

        return createPendingRenewalBill(student, project, parentUserId, amount, discount, actual,
                serviceStart, serviceEnd, project.getProjectName() + "（续费）",
                LocalDateTime.now().plusDays(14));
    }

    /**
     * 管理端未预选套餐时：家长自选套餐生成首次待缴账单并挂待支付合约。
     */
    private BillOrder createParentFirstActivateBill(StudentProfile student, ServiceProject project,
                                                    Long parentUserId, StudentContract contract) {
        BigDecimal amount = defaultAmount(project.getProjectPrice());
        BigDecimal discount = contract == null || contract.getDiscountAmount() == null
                ? BigDecimal.ZERO : contract.getDiscountAmount();
        BigDecimal actual = calcActualAmount(amount, discount);
        LocalDate serviceStart = LocalDate.now();
        int durationDays = project.getDurationDays() == null ? 180 : project.getDurationDays();
        LocalDate serviceEnd = serviceStart.plusDays(Math.max(durationDays, 1) - 1L);

        BillOrder bill = new BillOrder();
        bill.setBillNo("HB" + GenUtil.genOrderNo());
        bill.setStudentId(student.getId());
        bill.setParentUserId(parentUserId);
        bill.setInstitutionId(student.getInstitutionId());
        bill.setCampusId(student.getCampusId());
        bill.setFeeType(FEE_TYPE_FIRST);
        bill.setPackageId(project.getId());
        bill.setBillPeriod(formatServicePeriod(serviceStart, serviceEnd));
        bill.setTitle(StringUtils.defaultIfBlank(project.getProjectName(), "首次开通套餐"));
        bill.setAmount(amount);
        bill.setDiscountAmount(discount);
        bill.setActualAmount(actual);
        bill.setStatus(BillStatus.PENDING.getCode());
        bill.setDeadline(LocalDateTime.now().plusDays(14));
        billOrderService.save(bill);

        BillItem item = new BillItem();
        item.setBillId(bill.getId());
        item.setItemName(project.getProjectName());
        item.setAmount(amount);
        item.setRemark(StringUtils.defaultIfBlank(project.getDescription(), project.getProjectName()));
        billItemService.save(item);

        if (contract == null) {
            contract = new StudentContract();
            contract.setStudentId(student.getId());
        }
        contract.setPackageId(project.getId());
        contract.setBillId(bill.getId());
        contract.setDiscountAmount(discount);
        contract.setStatus(CONTRACT_PENDING);
        contract.setStartDate(serviceStart);
        contract.setExpireDate(serviceEnd);
        if (contract.getId() == null) {
            studentContractService.save(contract);
        } else {
            studentContractService.updateById(contract);
        }

        student.setPackageName(project.getProjectName());
        studentProfileService.updateById(student);
        return bill;
    }

    private boolean hasCompletedFirstPayment(Long studentId, StudentContract contract) {
        if (contract == null || contract.getPackageId() == null) {
            return false;
        }
        long paidCount = billOrderService.count(new LambdaQueryWrapper<BillOrder>()
                .eq(BillOrder::getStudentId, studentId)
                .eq(BillOrder::getStatus, BillStatus.PAID.getCode()));
        return paidCount > 0;
    }

    private BillOrder findPendingFirstBill(Long studentId) {
        return billOrderService.getOne(new LambdaQueryWrapper<BillOrder>()
                .eq(BillOrder::getStudentId, studentId)
                .eq(BillOrder::getFeeType, FEE_TYPE_FIRST)
                .in(BillOrder::getStatus, BillStatus.PENDING.getCode(), BillStatus.PAYING.getCode())
                .orderByDesc(BillOrder::getId)
                .last("limit 1"));
    }

    @Override
    public LocalDate[] parseServicePeriod(BillOrder bill) {
        if (bill == null || StringUtils.isBlank(bill.getBillPeriod())) {
            return null;
        }
        String raw = bill.getBillPeriod().trim();
        String[] parts;
        if (raw.contains("~")) {
            parts = raw.split("~", 2);
        } else if (raw.contains("|")) {
            parts = raw.split("\\|", 2);
        } else {
            return null;
        }
        if (parts.length != 2) {
            return null;
        }
        try {
            return new LocalDate[]{LocalDate.parse(parts[0].trim(), DATE_FMT), LocalDate.parse(parts[1].trim(), DATE_FMT)};
        } catch (Exception ignored) {
            return null;
        }
    }

    private BillOrder createPendingRenewalBill(StudentProfile student, ServiceProject project, Long parentUserId,
                                             BigDecimal amount, BigDecimal discount, BigDecimal actual,
                                             LocalDate serviceStartDate, LocalDate serviceEndDate,
                                             String title, LocalDateTime deadline) {
        BillOrder bill = new BillOrder();
        bill.setBillNo("HB" + GenUtil.genOrderNo());
        bill.setStudentId(student.getId());
        bill.setParentUserId(parentUserId);
        bill.setInstitutionId(student.getInstitutionId());
        bill.setCampusId(student.getCampusId());
        bill.setFeeType(FEE_TYPE_RENEW);
        bill.setPackageId(project.getId());
        bill.setBillPeriod(formatServicePeriod(serviceStartDate, serviceEndDate));
        bill.setTitle(StringUtils.defaultIfBlank(title, project.getProjectName() + "（续费）"));
        bill.setAmount(amount);
        bill.setDiscountAmount(discount);
        bill.setActualAmount(actual);
        bill.setStatus(BillStatus.PENDING.getCode());
        bill.setDeadline(deadline == null ? LocalDateTime.now().plusDays(14) : deadline);
        billOrderService.save(bill);

        BillItem item = new BillItem();
        item.setBillId(bill.getId());
        item.setItemName(project.getProjectName());
        item.setAmount(amount);
        item.setRemark(StringUtils.defaultIfBlank(project.getDescription(), project.getProjectName()));
        billItemService.save(item);
        return bill;
    }

    private StudentProfile requireStudent(Long studentId) {
        StudentProfile student = studentProfileService.getById(studentId);
        if (student == null) {
            throw new BizException("学员不存在");
        }
        return student;
    }

    private ServiceProject requirePackage(Long packageId, Long institutionId) {
        ServiceProject project = serviceProjectService.getById(packageId);
        if (project == null || !Objects.equals(project.getStatus(), 1)) {
            throw new BizException("套餐不存在或已停用");
        }
        if (institutionId != null && !Objects.equals(institutionId, project.getInstitutionId())) {
            throw new BizException("套餐与学员不属于同一机构");
        }
        return project;
    }

    private StudentContract requireRenewableContract(Long studentId) {
        StudentContract contract = studentContractService.getOne(new LambdaQueryWrapper<StudentContract>()
                .eq(StudentContract::getStudentId, studentId)
                .last("limit 1"));
        if (contract == null) {
            throw new BizException("该学员尚未建立托管合约，请先完成首次缴费录入");
        }
        long paidCount = billOrderService.count(new LambdaQueryWrapper<BillOrder>()
                .eq(BillOrder::getStudentId, studentId)
                .eq(BillOrder::getStatus, BillStatus.PAID.getCode()));
        if (paidCount <= 0) {
            throw new BizException("该学员尚未完成首次缴费，请使用首次缴费录入");
        }
        return contract;
    }

    private void validateServicePeriod(LocalDate start, LocalDate end, StudentContract contract) {
        if (start == null || end == null) {
            throw new BizException("续费服务期不能为空");
        }
        if (end.isBefore(start)) {
            throw new BizException("服务结束日期不能早于开始日期");
        }
        LocalDate today = LocalDate.now();
        if (start.isBefore(today)) {
            throw new BizException("续费开始日期不能早于今天");
        }
        if (contract.getExpireDate() != null && !contract.getExpireDate().isBefore(today)
                && start.isBefore(contract.getExpireDate().plusDays(1))) {
            throw new BizException("续费开始日期应不早于当前合约结束日期的次日");
        }
    }

    private void validateAmounts(BigDecimal amount, BigDecimal discount, BigDecimal actual) {
        BigDecimal payable = defaultAmount(amount);
        BigDecimal discountAmount = defaultAmount(discount);
        BigDecimal actualAmount = defaultAmount(actual);
        if (discountAmount.compareTo(payable) > 0) {
            throw new BizException("优惠金额不能大于应付金额");
        }
        BigDecimal expected = calcActualAmount(payable, discountAmount);
        if (actualAmount.compareTo(expected) != 0) {
            throw new BizException("实付金额与应付减优惠不一致");
        }
    }

    private void validateNoDuplicatePendingRenewal(Long studentId) {
        if (hasPendingRenewalBill(studentId)) {
            throw new BizException("该学员已有待缴续费账单，请勿重复生成");
        }
    }

    private boolean hasPendingRenewalBill(Long studentId) {
        return findPendingRenewalBill(studentId) != null;
    }

    private BillOrder findPendingRenewalBill(Long studentId) {
        return billOrderService.getOne(new LambdaQueryWrapper<BillOrder>()
                .eq(BillOrder::getStudentId, studentId)
                .eq(BillOrder::getFeeType, FEE_TYPE_RENEW)
                .in(BillOrder::getStatus, BillStatus.PENDING.getCode(), BillStatus.PAYING.getCode())
                .orderByDesc(BillOrder::getId)
                .last("limit 1"));
    }

    private void validateParentStudent(Long parentUserId, Long studentId) {
        hostingContextHelper.requireParent();
        if (!Objects.equals(hostingContextHelper.getCurrentUserId(), parentUserId)) {
            throw new BizException("无权操作");
        }
        hostingContextHelper.validateParentStudentAccess(studentId);
    }

    private LocalDate resolveSelfRenewStartDate(StudentContract contract) {
        LocalDate today = LocalDate.now();
        if (contract == null || contract.getExpireDate() == null) {
            return today;
        }
        if (!contract.getExpireDate().isBefore(today)) {
            return contract.getExpireDate().plusDays(1);
        }
        return today;
    }

    private PackageDetailVo toPackageDetailVo(ServiceProject project) {
        PackageDetailVo vo = new PackageDetailVo();
        vo.setPackageId(project.getId());
        vo.setPackageName(project.getProjectName());
        vo.setDescription(project.getDescription());
        vo.setPrice(project.getProjectPrice());
        String label = StringUtils.trimToEmpty(project.getPeriodLabel());
        if (StringUtils.isBlank(label) || label.matches("\\d+") || "6月的".equals(label) || label.endsWith("的")) {
            label = project.getDurationDays() == null ? "月" : project.getDurationDays() + "天";
        }
        vo.setPeriodLabel(label);
        vo.setDurationDays(project.getDurationDays() == null ? 180 : project.getDurationDays());
        return vo;
    }

    private Long requireParentUserId(Long studentId) {
        Long parentUserId = resolveParentUserId(studentId);
        if (parentUserId == null) {
            throw new BizException("学员尚未绑定家长账号，请先完成首次缴费录入");
        }
        return parentUserId;
    }

    private Long resolveParentUserId(Long studentId) {
        StudentParentRelation relation = studentParentRelationService.getOne(new LambdaQueryWrapper<StudentParentRelation>()
                .eq(StudentParentRelation::getStudentId, studentId)
                .orderByDesc(StudentParentRelation::getIsPrimary)
                .orderByAsc(StudentParentRelation::getId)
                .last("limit 1"));
        return relation == null ? null : relation.getParentUserId();
    }

    private String formatServicePeriod(LocalDate start, LocalDate end) {
        return start.format(DATE_FMT) + "~" + end.format(DATE_FMT);
    }

    private BigDecimal calcActualAmount(BigDecimal amount, BigDecimal discount) {
        BigDecimal actual = defaultAmount(amount).subtract(defaultAmount(discount));
        return actual.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : actual;
    }

    private BigDecimal defaultAmount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
