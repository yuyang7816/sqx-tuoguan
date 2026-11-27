package com.sqx.app.hosting.contract.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.app.hosting.auth.service.HostingAccountService;
import com.sqx.app.hosting.contract.service.HostingContractService;
import com.sqx.app.hosting.db.service.*;
import com.sqx.app.hosting.domain.bo.AssignPackageBo;
import com.sqx.app.hosting.domain.bo.PackageInfoBo;
import com.sqx.app.hosting.domain.entity.*;
import com.sqx.app.hosting.domain.vo.PackageDetailVo;
import com.sqx.app.hosting.domain.vo.StudentContractVo;
import com.sqx.app.hosting.enums.BillStatus;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.app.hosting.payment.service.HostingRenewalBillService;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.core.utils.GenUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 学员托管合约服务实现。
 */
@Service
public class HostingContractServiceImpl implements HostingContractService {

    private static final int CONTRACT_PENDING = 1;
    private static final int CONTRACT_ACTIVE = 2;
    private static final int CONTRACT_EXPIRED = 3;
    private static final String FEE_TYPE_FIRST = "首次缴费";
    /** 新增家长时已选套餐、尚未绑定学员的待关联账单 */
    private static final String FEE_TYPE_FIRST_PENDING = "首次缴费待绑定";

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private IStudentProfileService iStudentProfileService;
    @Resource
    private IServiceProjectService iServiceProjectService;
    @Resource
    private IStudentContractService iStudentContractService;
    @Resource
    private IBillOrderService iBillOrderService;
    @Resource
    private IBillItemService iBillItemService;
    @Resource
    private IStudentParentRelationService iStudentParentRelationService;
    @Resource
    private IOrgClassService iOrgClassService;
    @Resource
    private HostingRenewalBillService hostingRenewalBillService;
    @Resource
    private HostingAccountService hostingAccountService;

    @Override
    public List<PackageDetailVo> listPackagesBySchool(Long schoolId) {
        hostingContextHelper.requireTeacher();
        if (schoolId == null) {
            throw new BizException("学校ID不能为空");
        }
        validateTeacherSchoolAccess(schoolId);
        List<ServiceProject> projects = iServiceProjectService.list(new LambdaQueryWrapper<ServiceProject>()
                .eq(ServiceProject::getInstitutionId, schoolId)
                .eq(ServiceProject::getStatus, 1)
                .orderByDesc(ServiceProject::getId));
        if (projects.isEmpty()) {
            return Collections.emptyList();
        }
        return projects.stream().map(this::toPackageDetailVo).collect(Collectors.toList());
    }

    @Override
    public PackageDetailVo packageDetail(PackageInfoBo bo) {
        ServiceProject project = requirePackage(bo.getPackageId());
        return toPackageDetailVo(project);
    }

    @Override
    public PackageDetailVo packageDetailForParent(PackageInfoBo bo) {
        hostingContextHelper.requireParent();
        ServiceProject project = requirePackage(bo.getPackageId());
        validateParentPackageAccess(project.getId(), project.getInstitutionId());
        return toPackageDetailVo(project);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudentContractVo assignPackage(AssignPackageBo bo) {
        hostingContextHelper.requireTeacher();
        StudentProfile student = iStudentProfileService.getById(bo.getStudentId());
        if (student == null) {
            throw new BizException(HostingError.STUDENT_NOT_FOUND);
        }
        if (student.getClassId() != null) {
            hostingContextHelper.validateTeacherClassAccess(student.getClassId());
        }
        ServiceProject project = requirePackage(bo.getPackageId());
        if (student.getInstitutionId() != null
                && !Objects.equals(student.getInstitutionId(), project.getInstitutionId())) {
            throw new BizException("套餐与学员不属于同一机构");
        }
        StudentParentRelation relation = iStudentParentRelationService.getOne(new LambdaQueryWrapper<StudentParentRelation>()
                .eq(StudentParentRelation::getStudentId, student.getId())
                .orderByDesc(StudentParentRelation::getIsPrimary)
                .orderByAsc(StudentParentRelation::getId)
                .last("limit 1"));
        if (relation == null) {
            throw new BizException("学员尚未绑定家长，无法生成合约账单");
        }

        BigDecimal amount = defaultAmount(project.getProjectPrice());
        StudentContract contract = iStudentContractService.getOne(new LambdaQueryWrapper<StudentContract>()
                .eq(StudentContract::getStudentId, student.getId())
                .last("limit 1"));
        BigDecimal discount = contract == null || contract.getDiscountAmount() == null
                ? BigDecimal.ZERO : contract.getDiscountAmount();
        if (contract == null) {
            contract = new StudentContract();
            contract.setStudentId(student.getId());
        }
        contract.setPackageId(project.getId());
        contract.setDiscountAmount(discount);
        contract.setStatus(CONTRACT_PENDING);

        BillOrder bill = resolvePendingBill(contract, student, relation.getParentUserId(), project, amount, discount);
        contract.setBillId(bill.getId());
        if (contract.getId() == null) {
            iStudentContractService.save(contract);
        } else {
            iStudentContractService.updateById(contract);
        }

        student.setPackageName(project.getProjectName());
        iStudentProfileService.updateById(student);
        return toContractVo(contract, project, bill);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudentContractVo getStudentContract(Long studentId) {
        StudentContract contract = iStudentContractService.getOne(new LambdaQueryWrapper<StudentContract>()
                .eq(StudentContract::getStudentId, studentId)
                .last("limit 1"));
        if (contract == null) {
            StudentProfile student = iStudentProfileService.getById(studentId);
            if (student == null || StringUtils.isBlank(student.getPackageName())) {
                return null;
            }
            StudentContractVo vo = new StudentContractVo();
            vo.setPackageName(student.getPackageName());
            vo.setExpireDate(student.getContractExpire());
            vo.setRemainingDays(calcRemainingDays(student.getContractExpire()));
            vo.setStatus(student.getContractExpire() != null
                    && student.getContractExpire().isBefore(LocalDate.now()) ? CONTRACT_EXPIRED
                    : (student.getContractExpire() != null ? CONTRACT_ACTIVE : CONTRACT_PENDING));
            vo.setStatusText(resolveStatusText(vo.getStatus()));
            return vo;
        }
        ServiceProject project = iServiceProjectService.getById(contract.getPackageId());
        BillOrder bill = contract.getBillId() == null ? null : iBillOrderService.getById(contract.getBillId());
        project = reconcileContractDuration(contract, project, bill);
        refreshContractStatus(contract);
        return toContractVo(contract, project, bill);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void activateContractByBill(BillOrder bill) {
        if (bill == null || bill.getPackageId() == null) {
            return;
        }
        StudentContract contract = iStudentContractService.getOne(new LambdaQueryWrapper<StudentContract>()
                .eq(StudentContract::getStudentId, bill.getStudentId())
                .last("limit 1"));
        ServiceProject project = iServiceProjectService.getById(bill.getPackageId());
        if (project == null) {
            return;
        }
        LocalDate startDate;
        LocalDate expireDate;
        LocalDate[] servicePeriod = hostingRenewalBillService.parseServicePeriod(bill);
        if (servicePeriod != null) {
            startDate = servicePeriod[0];
            expireDate = servicePeriod[1];
        } else if (contract != null && contract.getExpireDate() != null && isRenewalBill(bill)) {
            LocalDate today = LocalDate.now();
            startDate = contract.getExpireDate().isBefore(today) ? today : contract.getExpireDate().plusDays(1);
            int durationDays = project.getDurationDays() == null ? 180 : project.getDurationDays();
            expireDate = startDate.plusDays(Math.max(durationDays, 1) - 1L);
        } else {
            startDate = LocalDate.now();
            int durationDays = project.getDurationDays() == null ? 180 : project.getDurationDays();
            expireDate = startDate.plusDays(Math.max(durationDays, 1) - 1L);
        }
        if (contract == null) {
            contract = new StudentContract();
            contract.setStudentId(bill.getStudentId());
        }
        contract.setPackageId(project.getId());
        contract.setBillId(bill.getId());
        contract.setDiscountAmount(defaultAmount(bill.getDiscountAmount()));
        contract.setStatus(CONTRACT_ACTIVE);
        contract.setStartDate(startDate);
        contract.setExpireDate(expireDate);
        if (contract.getId() == null) {
            iStudentContractService.save(contract);
        } else {
            iStudentContractService.updateById(contract);
        }

        bill.setBillPeriod(formatServicePeriod(startDate, expireDate));
        iBillOrderService.updateById(bill);

        StudentProfile student = iStudentProfileService.getById(bill.getStudentId());
        if (student != null) {
            student.setPackageName(project.getProjectName());
            student.setContractExpire(expireDate);
            iStudentProfileService.updateById(student);
        }
    }

    private BillOrder resolvePendingBill(StudentContract contract, StudentProfile student, Long parentUserId,
                                         ServiceProject project, BigDecimal amount, BigDecimal discount) {
        BillOrder bill = contract.getBillId() == null ? null : iBillOrderService.getById(contract.getBillId());
        if (bill != null && !BillStatus.PAID.getCode().equals(bill.getStatus())
                && !BillStatus.REFUNDED.getCode().equals(bill.getStatus())) {
            bill.setTitle(project.getProjectName());
            bill.setAmount(amount);
            bill.setDiscountAmount(discount);
            bill.setActualAmount(calcActualAmount(amount, discount));
            bill.setPackageId(project.getId());
            bill.setStatus(BillStatus.PENDING.getCode());
            bill.setParentUserId(parentUserId);
            iBillOrderService.updateById(bill);
            replaceBillItem(bill.getId(), project);
            return bill;
        }
        bill = new BillOrder();
        bill.setBillNo("HB" + GenUtil.genOrderNo());
        bill.setStudentId(student.getId());
        bill.setParentUserId(parentUserId);
        bill.setInstitutionId(student.getInstitutionId());
        bill.setCampusId(student.getCampusId());
        bill.setFeeType("托管订单");
        bill.setPackageId(project.getId());
        bill.setTitle(project.getProjectName());
        bill.setAmount(amount);
        bill.setDiscountAmount(discount);
        bill.setActualAmount(calcActualAmount(amount, discount));
        bill.setStatus(BillStatus.PENDING.getCode());
        bill.setDeadline(LocalDateTime.now().plusDays(7));
        iBillOrderService.save(bill);
        replaceBillItem(bill.getId(), project);
        return bill;
    }

    private void replaceBillItem(Long billId, ServiceProject project) {
        iBillItemService.remove(new LambdaQueryWrapper<BillItem>().eq(BillItem::getBillId, billId));
        BillItem item = new BillItem();
        item.setBillId(billId);
        item.setItemName(project.getProjectName());
        item.setAmount(defaultAmount(project.getProjectPrice()));
        item.setRemark(StringUtils.defaultIfBlank(project.getDescription(), project.getProjectName()));
        iBillItemService.save(item);
    }

    private StudentContractVo toContractVo(StudentContract contract, ServiceProject project, BillOrder bill) {
        StudentContractVo vo = new StudentContractVo();
        vo.setContractId(contract.getId());
        vo.setPackageId(contract.getPackageId());
        vo.setPackageName(project == null ? null : project.getProjectName());
        vo.setBillId(contract.getBillId());
        vo.setStatus(contract.getStatus());
        vo.setStatusText(resolveStatusText(contract.getStatus()));
        vo.setDiscountAmount(defaultAmount(contract.getDiscountAmount()));
        vo.setStartDate(contract.getStartDate());
        vo.setExpireDate(contract.getExpireDate());
        vo.setRemainingDays(calcRemainingDays(contract.getExpireDate()));
        if (contract.getStartDate() != null && contract.getExpireDate() != null) {
            long days = ChronoUnit.DAYS.between(contract.getStartDate(), contract.getExpireDate()) + 1;
            vo.setDurationDays((int) Math.max(days, 1));
            vo.setServicePeriod(formatServicePeriod(contract.getStartDate(), contract.getExpireDate())
                    .replace("~", " ~ "));
        }
        if (project != null) {
            vo.setPackagePrice(defaultAmount(project.getProjectPrice()));
            vo.setPackageDurationDays(project.getDurationDays());
            vo.setPeriodLabel(resolvePeriodLabel(project));
        }
        if (bill != null) {
            vo.setPayAmount(defaultAmount(bill.getActualAmount() != null ? bill.getActualAmount() : bill.getAmount()));
            if (vo.getPackagePrice() == null) {
                vo.setPackagePrice(defaultAmount(bill.getAmount()));
            }
        } else if (project != null) {
            vo.setPayAmount(calcActualAmount(defaultAmount(project.getProjectPrice()), vo.getDiscountAmount()));
        }
        return vo;
    }

    /**
     * 纠正历史脏数据：
     * 1) 已支付账单的套餐与合约 packageId 不一致时，以账单为准；
     * 2) 合约跨度与套餐有效天数不一致时，按 start + durationDays - 1 重算到期日。
     * 仅当账单账期恰好为 N 个套餐周期且与合约起止一致时，视为人工多周期购买并保留。
     */
    private ServiceProject reconcileContractDuration(StudentContract contract, ServiceProject project, BillOrder bill) {
        if (contract == null) {
            return project;
        }
        boolean dirty = false;

        if (bill != null && bill.getPackageId() != null
                && BillStatus.PAID.getCode().equals(bill.getStatus())
                && !Objects.equals(contract.getPackageId(), bill.getPackageId())) {
            contract.setPackageId(bill.getPackageId());
            dirty = true;
            ServiceProject billProject = iServiceProjectService.getById(bill.getPackageId());
            if (billProject != null) {
                project = billProject;
            }
        }

        if (project == null || contract.getStartDate() == null || contract.getExpireDate() == null
                || project.getDurationDays() == null || project.getDurationDays() <= 0) {
            if (dirty) {
                iStudentContractService.updateById(contract);
                syncStudentContractSnapshot(contract, project);
            }
            return project;
        }

        int durationDays = project.getDurationDays();
        long exclusiveSpan = ChronoUnit.DAYS.between(contract.getStartDate(), contract.getExpireDate());
        // 正确：含首尾共 durationDays 天 → exclusive=durationDays-1
        // 旧 off-by-one：plusDays(durationDays) → exclusive=durationDays，视为已对齐不改
        if (exclusiveSpan == durationDays - 1L || exclusiveSpan == (long) durationDays) {
            if (dirty) {
                iStudentContractService.updateById(contract);
                syncStudentContractSnapshot(contract, project);
            }
            return project;
        }

        LocalDate[] billPeriod = hostingRenewalBillService.parseServicePeriod(bill);
        if (billPeriod != null) {
            long billInclusive = ChronoUnit.DAYS.between(billPeriod[0], billPeriod[1]) + 1;
            if (billInclusive > 0 && billInclusive % durationDays == 0
                    && billPeriod[0].equals(contract.getStartDate())
                    && billPeriod[1].equals(contract.getExpireDate())) {
                if (dirty) {
                    iStudentContractService.updateById(contract);
                    syncStudentContractSnapshot(contract, project);
                }
                return project;
            }
        }

        LocalDate expectedExpire = contract.getStartDate()
                .plusDays(Math.max(durationDays, 1) - 1L);
        if (!expectedExpire.equals(contract.getExpireDate())) {
            contract.setExpireDate(expectedExpire);
            dirty = true;
        }
        if (dirty) {
            iStudentContractService.updateById(contract);
            if (bill != null) {
                bill.setBillPeriod(formatServicePeriod(contract.getStartDate(), expectedExpire));
                if (bill.getPackageId() == null) {
                    bill.setPackageId(contract.getPackageId());
                }
                iBillOrderService.updateById(bill);
            }
            syncStudentContractSnapshot(contract, project);
        }
        return project;
    }

    private void syncStudentContractSnapshot(StudentContract contract, ServiceProject project) {
        StudentProfile student = iStudentProfileService.getById(contract.getStudentId());
        if (student == null) {
            return;
        }
        if (project != null && StringUtils.isNotBlank(project.getProjectName())) {
            student.setPackageName(project.getProjectName());
        }
        student.setContractExpire(contract.getExpireDate());
        iStudentProfileService.updateById(student);
    }

    private String resolveStatusText(Integer status) {
        if (Objects.equals(status, CONTRACT_PENDING)) {
            return "待支付";
        }
        if (Objects.equals(status, CONTRACT_ACTIVE)) {
            return "生效中";
        }
        if (Objects.equals(status, CONTRACT_EXPIRED)) {
            return "已过期";
        }
        return "未知";
    }

    private void refreshContractStatus(StudentContract contract) {
        if (contract.getExpireDate() != null
                && CONTRACT_ACTIVE == contract.getStatus()
                && contract.getExpireDate().isBefore(LocalDate.now())) {
            contract.setStatus(CONTRACT_EXPIRED);
            iStudentContractService.updateById(contract);
        }
    }

    private PackageDetailVo toPackageDetailVo(ServiceProject project) {
        PackageDetailVo vo = new PackageDetailVo();
        vo.setPackageId(project.getId());
        vo.setPackageName(project.getProjectName());
        vo.setDescription(project.getDescription());
        vo.setPrice(project.getProjectPrice());
        vo.setPeriodLabel(resolvePeriodLabel(project));
        vo.setDurationDays(project.getDurationDays() == null ? 180 : project.getDurationDays());
        return vo;
    }

    /** 周期标签应为「月/学期」等文案；纯数字或异常脏数据回退为有效天数说明。 */
    private String resolvePeriodLabel(ServiceProject project) {
        if (project == null) {
            return "月";
        }
        String label = StringUtils.trimToEmpty(project.getPeriodLabel());
        if (StringUtils.isBlank(label) || label.matches("\\d+") || "6月的".equals(label) || label.endsWith("的")) {
            return project.getDurationDays() == null ? "月" : project.getDurationDays() + "天";
        }
        return label;
    }

    private String formatServicePeriod(LocalDate start, LocalDate end) {
        return start + "~" + end;
    }

    private void validateTeacherSchoolAccess(Long schoolId) {
        TeacherProfile profile = hostingContextHelper.getTeacherProfile();
        if (profile != null && Objects.equals(profile.getInstitutionId(), schoolId)) {
            return;
        }
        List<Long> classIds = hostingContextHelper.getTeacherClassIds();
        if (classIds.isEmpty()) {
            throw new BizException(HostingError.ACCESS_DENIED);
        }
        boolean matched = iOrgClassService.listByIds(classIds).stream()
                .anyMatch(clazz -> Objects.equals(clazz.getInstitutionId(), schoolId));
        if (!matched) {
            throw new BizException(HostingError.ACCESS_DENIED);
        }
    }

    private void validateParentPackageAccess(Long packageId, Long institutionId) {
        List<Long> studentIds = hostingContextHelper.getParentStudentIds();
        if (studentIds.isEmpty()) {
            throw new BizException(HostingError.ACCESS_DENIED);
        }
        boolean matchedInstitution = institutionId != null
                && iStudentProfileService.listByIds(studentIds).stream()
                .anyMatch(student -> Objects.equals(student.getInstitutionId(), institutionId));
        if (matchedInstitution) {
            return;
        }
        // 孩子合约已绑定该套餐也可查看详情（兼容机构 ID 为空或历史数据不一致）
        long contractCount = iStudentContractService.count(new LambdaQueryWrapper<StudentContract>()
                .in(StudentContract::getStudentId, studentIds)
                .eq(StudentContract::getPackageId, packageId));
        if (contractCount <= 0) {
            throw new BizException(HostingError.ACCESS_DENIED);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void bindPendingFirstPackageIfAny(ParentProfile parent, StudentProfile student) {
        if (parent == null || parent.getUserId() == null || student == null || student.getId() == null) {
            return;
        }
        BillOrder pending = iBillOrderService.getOne(new LambdaQueryWrapper<BillOrder>()
                .eq(BillOrder::getParentUserId, parent.getUserId())
                .eq(BillOrder::getFeeType, FEE_TYPE_FIRST_PENDING)
                .and(w -> w.isNull(BillOrder::getStudentId).or().eq(BillOrder::getStudentId, 0L))
                .orderByAsc(BillOrder::getId)
                .last("limit 1"));
        if (pending == null || pending.getPackageId() == null) {
            return;
        }
        // 该孩子若已有生效合约，跳过，留给后续孩子一对一绑定
        StudentContract existing = iStudentContractService.getOne(new LambdaQueryWrapper<StudentContract>()
                .eq(StudentContract::getStudentId, student.getId())
                .last("limit 1"));
        if (existing != null && existing.getPackageId() != null
                && Objects.equals(existing.getStatus(), CONTRACT_ACTIVE)) {
            return;
        }
        ServiceProject project = iServiceProjectService.getById(pending.getPackageId());
        if (project == null) {
            throw new BizException("家长预选套餐不存在，无法关联到孩子");
        }
        if (student.getInstitutionId() != null
                && project.getInstitutionId() != null
                && !Objects.equals(student.getInstitutionId(), project.getInstitutionId())) {
            throw new BizException("预选套餐与孩子所属机构不一致，请更换学校或重新选择套餐");
        }

        LocalDate startDate = LocalDate.now();
        int durationDays = project.getDurationDays() == null ? 30 : project.getDurationDays();
        LocalDate endDate = startDate.plusDays(Math.max(durationDays, 1) - 1L);
        LocalDate[] servicePeriod = hostingRenewalBillService.parseServicePeriod(pending);
        if (servicePeriod != null) {
            startDate = servicePeriod[0];
            endDate = servicePeriod[1];
        }

        pending.setStudentId(student.getId());
        pending.setFeeType(FEE_TYPE_FIRST);
        pending.setBillPeriod(formatServicePeriod(startDate, endDate));
        if (pending.getInstitutionId() == null) {
            pending.setInstitutionId(student.getInstitutionId());
        }
        if (pending.getCampusId() == null) {
            pending.setCampusId(student.getCampusId());
        }
        iBillOrderService.updateById(pending);

        StudentContract contract = existing != null ? existing : new StudentContract();
        if (contract.getStudentId() == null) {
            contract.setStudentId(student.getId());
        }
        contract.setPackageId(project.getId());
        contract.setBillId(pending.getId());
        contract.setDiscountAmount(pending.getDiscountAmount() == null ? BigDecimal.ZERO : pending.getDiscountAmount());
        contract.setStatus(CONTRACT_ACTIVE);
        contract.setStartDate(startDate);
        contract.setExpireDate(endDate);
        if (contract.getId() == null) {
            iStudentContractService.save(contract);
        } else {
            iStudentContractService.updateById(contract);
        }

        student.setPackageName(project.getProjectName());
        student.setContractExpire(endDate);
        iStudentProfileService.updateById(student);
        hostingAccountService.enableParentLogin(parent.getUserId());
    }

    private ServiceProject requirePackage(Long packageId) {
        ServiceProject project = iServiceProjectService.getById(packageId);
        if (project == null || !Objects.equals(project.getStatus(), 1)) {
            throw new BizException("套餐不存在或已停用");
        }
        return project;
    }

    private BigDecimal calcActualAmount(BigDecimal amount, BigDecimal discount) {
        BigDecimal actual = defaultAmount(amount).subtract(defaultAmount(discount));
        return actual.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : actual;
    }

    private BigDecimal defaultAmount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private Long calcRemainingDays(LocalDate expireDate) {
        if (expireDate == null) {
            return null;
        }
        long days = ChronoUnit.DAYS.between(LocalDate.now(), expireDate);
        return Math.max(days, 0);
    }

    private boolean isRenewalBill(BillOrder bill) {
        if (bill == null || bill.getFeeType() == null) {
            return false;
        }
        return HostingRenewalBillService.FEE_TYPE_RENEW.equals(bill.getFeeType())
                || "托管订单".equals(bill.getFeeType());
    }
}
