package com.sqx.app.hosting.payment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sqx.app.hosting.db.service.IBillItemService;
import com.sqx.app.hosting.db.service.IBillOrderService;
import com.sqx.app.hosting.db.service.IOrgInstitutionService;
import com.sqx.app.hosting.db.service.IStudentContractService;
import com.sqx.app.hosting.db.service.IStudentProfileService;
import com.sqx.app.hosting.domain.bo.BillInfoBo;
import com.sqx.app.hosting.domain.bo.BillPageBo;
import com.sqx.app.hosting.domain.bo.ParentSelfRenewBo;
import com.sqx.app.hosting.domain.bo.StudentInfoBo;
import com.sqx.app.hosting.domain.entity.BillItem;
import com.sqx.app.hosting.domain.entity.BillOrder;
import com.sqx.app.hosting.domain.entity.OrgInstitution;
import com.sqx.app.hosting.domain.entity.StudentContract;
import com.sqx.app.hosting.domain.entity.StudentProfile;
import com.sqx.app.hosting.domain.vo.BillItemVo;
import com.sqx.app.hosting.domain.vo.BillVo;
import com.sqx.app.hosting.domain.vo.PackageDetailVo;
import com.sqx.app.hosting.domain.vo.ParentPaymentBillsVo;
import com.sqx.app.hosting.domain.vo.ParentSelfRenewVo;
import com.sqx.app.hosting.enums.BillStatus;
import com.sqx.app.hosting.enums.HostingError;
import com.sqx.app.hosting.payment.service.HostingRenewalBillService;
import com.sqx.app.hosting.payment.service.ParentPaymentService;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.mybatis.utils.PageUtil;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;



/**
 * Parent Payment Service 服务实现。
 */
@Service
public class ParentPaymentServiceImpl implements ParentPaymentService {

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private IBillOrderService iBillOrderService;
    @Resource
    private IBillItemService iBillItemService;
    @Resource
    private IStudentProfileService iStudentProfileService;
    @Resource
    private IStudentContractService iStudentContractService;
    @Resource
    private IOrgInstitutionService iOrgInstitutionService;
    @Resource
    private HostingRenewalBillService hostingRenewalBillService;

    /**
     * 缴费中心：汇总统计 + 未缴账单 + 历史记录。
     */
    public ParentPaymentBillsVo list(BillPageBo bo) {
        hostingContextHelper.requireParent();
        Long userId = hostingContextHelper.getCurrentUserId();
        Map<Long, String> schoolNameCache = new HashMap<>();
        Map<Long, StudentProfile> studentCache = new HashMap<>();

        QueryWrapper<BillOrder> unpaidQw = baseBillQuery(userId, bo.getStudentId());
        unpaidQw.lambda()
                .in(BillOrder::getStatus, BillStatus.PENDING.getCode(), BillStatus.PAYING.getCode())
                .orderByDesc(BillOrder::getCreateTime);
        List<BillOrder> unpaidOrders = iBillOrderService.list(unpaidQw);

        BigDecimal pendingAmount = BigDecimal.ZERO;
        LocalDateTime pendingLatestUpdateTime = null;
        for (BillOrder bill : unpaidOrders) {
            pendingAmount = pendingAmount.add(defaultAmount(bill.getActualAmount()));
            if (bill.getCreateTime() != null
                    && (pendingLatestUpdateTime == null || bill.getCreateTime().isAfter(pendingLatestUpdateTime))) {
                pendingLatestUpdateTime = bill.getCreateTime();
            }
        }

        LocalDateTime yearStart = LocalDate.now().withDayOfYear(1).atStartOfDay();
        LocalDateTime yearEnd = yearStart.plusYears(1);
        QueryWrapper<BillOrder> yearPaidQw = baseBillQuery(userId, bo.getStudentId());
        yearPaidQw.lambda()
                .eq(BillOrder::getStatus, BillStatus.PAID.getCode())
                .ge(BillOrder::getPayTime, yearStart)
                .lt(BillOrder::getPayTime, yearEnd);
        List<BillOrder> yearPaidOrders = iBillOrderService.list(yearPaidQw);
        BigDecimal yearPaidAmount = yearPaidOrders.stream()
                .map(bill -> defaultAmount(bill.getActualAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Page<BillOrder> page = PageUtil.initPage(bo.getPage(), bo.getLimit());
        QueryWrapper<BillOrder> historyQw = baseBillQuery(userId, bo.getStudentId());
        historyQw.lambda()
                .eq(BillOrder::getStatus, BillStatus.PAID.getCode())
                .orderByDesc(BillOrder::getPayTime)
                .orderByDesc(BillOrder::getCreateTime);
        IPage<BillOrder> historyPage = iBillOrderService.page(page, historyQw);
        List<BillVo> historyBills = historyPage.getRecords().stream()
                .map(bill -> toListVo(bill, schoolNameCache, studentCache))
                .collect(Collectors.toList());

        ParentPaymentBillsVo vo = new ParentPaymentBillsVo();
        vo.setPendingAmount(pendingAmount);
        vo.setPendingLatestUpdateTime(pendingLatestUpdateTime);
        vo.setYearPaidAmount(yearPaidAmount);
        vo.setSuccessBillCount(yearPaidOrders.size());
        vo.setUnpaidBills(unpaidOrders.stream()
                .map(bill -> toListVo(bill, schoolNameCache, studentCache))
                .collect(Collectors.toList()));
        vo.setHistoryBills(PageUtil.copyPage(historyPage, historyBills));
        return vo;
    }

    /**
     * detail
     */
    public BillVo detail(BillInfoBo bo) {
        hostingContextHelper.requireParent();
        Long userId = hostingContextHelper.getCurrentUserId();
        BillOrder bill = iBillOrderService.getById(bo.getBillId());
        if (Objects.isNull(bill) || !Objects.equals(bill.getParentUserId(), userId)) {
            throw new BizException(HostingError.BILL_NOT_FOUND);
        }
        return toDetailVo(bill);
    }

    @Override
    public List<PackageDetailVo> listRenewPackages(StudentInfoBo bo) {
        hostingContextHelper.requireParent();
        Long userId = hostingContextHelper.getCurrentUserId();
        hostingContextHelper.validateParentStudentAccess(bo.getStudentId());
        return hostingRenewalBillService.listParentRenewPackages(userId, bo.getStudentId());
    }

    @Override
    public ParentSelfRenewVo selfRenew(ParentSelfRenewBo bo) {
        hostingContextHelper.requireParent();
        Long userId = hostingContextHelper.getCurrentUserId();
        BillOrder bill = hostingRenewalBillService.createParentSelfRenewBill(
                userId, bo.getStudentId(), bo.getPackageId());
        ParentSelfRenewVo vo = new ParentSelfRenewVo();
        vo.setBillId(bill.getId());
        vo.setBillNo(bill.getBillNo());
        vo.setReused(Boolean.FALSE);
        return vo;
    }

    private QueryWrapper<BillOrder> baseBillQuery(Long parentUserId, Long studentId) {
        QueryWrapper<BillOrder> qw = new QueryWrapper<>();
        qw.lambda()
                .eq(BillOrder::getParentUserId, parentUserId)
                .eq(Objects.nonNull(studentId), BillOrder::getStudentId, studentId);
        return qw;
    }

    private BillVo toListVo(BillOrder bill, Map<Long, String> schoolNameCache, Map<Long, StudentProfile> studentCache) {
        BillVo vo = new BillVo();
        BeanUtils.copyProperties(bill, vo);
        fillCommonFields(bill, vo, schoolNameCache, studentCache);
        return vo;
    }

    private BillVo toDetailVo(BillOrder bill) {
        BillVo vo = new BillVo();
        BeanUtils.copyProperties(bill, vo);
        fillCommonFields(bill, vo, new HashMap<>(), new HashMap<>());
        QueryWrapper<BillItem> iqw = new QueryWrapper<>();
        iqw.lambda().eq(BillItem::getBillId, bill.getId());
        List<BillItemVo> items = iBillItemService.list(iqw).stream().map(item -> {
            BillItemVo iv = new BillItemVo();
            BeanUtils.copyProperties(item, iv);
            return iv;
        }).collect(Collectors.toList());
        vo.setItems(items);
        return vo;
    }

    private void fillCommonFields(BillOrder bill, BillVo vo, Map<Long, String> schoolNameCache,
                                  Map<Long, StudentProfile> studentCache) {
        vo.setBillDate(bill.getCreateTime());
        vo.setBillPeriod(resolveDisplayBillPeriod(bill));
        vo.setLimitedOffer(hasLimitedOffer(bill));
        StudentProfile student = studentCache.computeIfAbsent(bill.getStudentId(),
                id -> iStudentProfileService.getById(id));
        if (Objects.nonNull(student)) {
            vo.setStudentName(student.getName());
        }
        Long institutionId = bill.getInstitutionId();
        if (institutionId == null && student != null) {
            institutionId = student.getInstitutionId();
        }
        vo.setSchoolName(resolveSchoolName(institutionId, schoolNameCache));
    }

    /**
     * 服务周期统一为 yyyy-MM-dd ~ yyyy-MM-dd；无账期时从合约起止日回填，不回退到创建时间。
     */
    private String resolveDisplayBillPeriod(BillOrder bill) {
        LocalDate[] period = hostingRenewalBillService.parseServicePeriod(bill);
        if (period != null) {
            return period[0] + " ~ " + period[1];
        }
        if (bill.getStudentId() == null) {
            return null;
        }
        StudentContract contract = null;
        if (bill.getId() != null) {
            contract = iStudentContractService.getOne(new LambdaQueryWrapper<StudentContract>()
                    .eq(StudentContract::getStudentId, bill.getStudentId())
                    .eq(StudentContract::getBillId, bill.getId())
                    .last("limit 1"));
        }
        if (contract == null) {
            contract = iStudentContractService.getOne(new LambdaQueryWrapper<StudentContract>()
                    .eq(StudentContract::getStudentId, bill.getStudentId())
                    .last("limit 1"));
        }
        if (contract != null && contract.getStartDate() != null && contract.getExpireDate() != null) {
            return contract.getStartDate() + " ~ " + contract.getExpireDate();
        }
        return null;
    }

    private boolean hasLimitedOffer(BillOrder bill) {
        return Objects.equals(bill.getStatus(), BillStatus.PENDING.getCode())
                && defaultAmount(bill.getDiscountAmount()).compareTo(BigDecimal.ZERO) > 0;
    }

    private String resolveSchoolName(Long institutionId, Map<Long, String> cache) {
        if (institutionId == null) {
            return null;
        }
        return cache.computeIfAbsent(institutionId, id -> {
            OrgInstitution institution = iOrgInstitutionService.getById(id);
            return institution == null ? null : institution.getName();
        });
    }

    private BigDecimal defaultAmount(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }
}
