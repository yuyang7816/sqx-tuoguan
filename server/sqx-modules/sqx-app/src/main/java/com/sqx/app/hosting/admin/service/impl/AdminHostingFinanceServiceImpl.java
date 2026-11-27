package com.sqx.app.hosting.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.hosting.admin.domain.vo.AdminPageVo;
import com.sqx.app.hosting.admin.service.AdminHostingFinanceService;
import com.sqx.app.hosting.admin.utils.AdminHostingConvertHelper;
import com.sqx.app.hosting.db.service.IBillOrderService;
import com.sqx.app.hosting.db.service.IParentProfileService;
import com.sqx.app.hosting.db.service.IPaymentOrderService;
import com.sqx.app.hosting.domain.entity.BillOrder;
import com.sqx.app.hosting.domain.entity.ParentProfile;
import com.sqx.app.hosting.domain.entity.PaymentOrder;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.mybatis.utils.PageUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;



/**
 * 管理端托管财务统计与充值退款服务实现。
 */
@Service
public class AdminHostingFinanceServiceImpl implements AdminHostingFinanceService {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Resource
    private IBillOrderService billOrderService;
    @Resource
    private IPaymentOrderService paymentOrderService;
    @Resource
    private IParentProfileService parentProfileService;

        /**
     * 充值/支付统计
     */
public Map<String, Object> payMoney(Integer timeflag) {
        LocalDateTime start;
        LocalDateTime end;
        if (Objects.equals(timeflag, 2)) {
            YearMonth month = YearMonth.now();
            start = month.atDay(1).atStartOfDay();
            end = month.atEndOfMonth().atTime(LocalTime.MAX);
        } else if (Objects.equals(timeflag, 3)) {
            LocalDate now = LocalDate.now();
            start = now.withDayOfYear(1).atStartOfDay();
            end = now.withDayOfYear(now.lengthOfYear()).atTime(LocalTime.MAX);
        } else {
            start = LocalDate.now().atStartOfDay();
            end = LocalDate.now().atTime(LocalTime.MAX);
        }
        List<BillOrder> paidOrders = billOrderService.list(new LambdaQueryWrapper<BillOrder>()
                .eq(BillOrder::getStatus, 3)
                .ge(BillOrder::getPayTime, start)
                .le(BillOrder::getPayTime, end));
        BigDecimal payMoney = paidOrders.stream().map(BillOrder::getActualAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal refundMoney = billOrderService.list(new LambdaQueryWrapper<BillOrder>()
                        .eq(BillOrder::getStatus, 5)
                        .ge(BillOrder::getUpdateTime, start)
                        .le(BillOrder::getUpdateTime, end))
                .stream().map(BillOrder::getActualAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("payMoney", payMoney);
        result.put("refundMoney", refundMoney);
        result.put("orderCount", paidOrders.size());
        return result;
    }

        /**
     * 分页查询充值记录
     */
public AdminPageVo selectUserRecharge(Long page, Long limit, String userName, String phone, String orderId, Integer state, String startTime, String endTime) {
        LambdaQueryWrapper<PaymentOrder> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.isNotBlank(userName) || StringUtils.isNotBlank(phone)) {
            LambdaQueryWrapper<ParentProfile> parentWrapper = new LambdaQueryWrapper<>();
            parentWrapper.like(StringUtils.isNotBlank(userName), ParentProfile::getName, userName);
            parentWrapper.like(StringUtils.isNotBlank(phone), ParentProfile::getPhone, phone);
            List<Long> userIds = parentProfileService.list(parentWrapper).stream().map(ParentProfile::getUserId).collect(java.util.stream.Collectors.toList());
            wrapper.in(!userIds.isEmpty(), PaymentOrder::getParentUserId, userIds);
            if (userIds.isEmpty()) {
                wrapper.eq(PaymentOrder::getId, -1);
            }
        }
        if (StringUtils.isNotBlank(orderId)) {
            wrapper.like(PaymentOrder::getPayNo, orderId);
        }
        if (state != null && state >= 0) {
            wrapper.eq(PaymentOrder::getStatus, state);
        }
        if (StringUtils.isNotBlank(startTime)) {
            wrapper.ge(PaymentOrder::getCreateTime, LocalDateTime.parse(startTime, DATE_TIME));
        }
        if (StringUtils.isNotBlank(endTime)) {
            wrapper.le(PaymentOrder::getCreateTime, LocalDateTime.parse(endTime, DATE_TIME));
        }
        wrapper.orderByDesc(PaymentOrder::getId);
        IPage<PaymentOrder> pageResult = paymentOrderService.page(PageUtil.initPage(page, limit), wrapper);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (PaymentOrder order : pageResult.getRecords()) {
            ParentProfile parent = parentProfileService.getOne(new LambdaQueryWrapper<ParentProfile>()
                    .eq(ParentProfile::getUserId, order.getParentUserId()).last("limit 1"));
            BillOrder bill = order.getBillId() == null ? null : billOrderService.getById(order.getBillId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("payDetailsId", order.getId());
            row.put("userName", parent == null ? "" : parent.getName());
            row.put("phone", parent == null ? "" : parent.getPhone());
            row.put("orderId", order.getPayNo());
            row.put("money", order.getAmount());
            row.put("refundMoney", Objects.equals(bill == null ? null : bill.getStatus(), 5) ? order.getAmount() : BigDecimal.ZERO);
            row.put("state", order.getStatus());
            row.put("classify", 1);
            row.put("createTime", AdminHostingConvertHelper.formatDateTime(order.getCreateTime()));
            rows.add(row);
        }
        AdminPageVo vo = new AdminPageVo();
        vo.setList(rows);
        vo.setTotal(pageResult.getTotal());
        return vo;
    }

        /**
     * 充值退款
     */
public void refundMoney(Long payDetailsId, BigDecimal refundMoney) {
        if (payDetailsId == null) {
            throw new BizException("payDetailsId不能为空");
        }
        if (refundMoney == null || refundMoney.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("退款金额无效");
        }
        PaymentOrder paymentOrder = paymentOrderService.getById(payDetailsId);
        if (paymentOrder == null) {
            throw new BizException("支付记录不存在");
        }
        if (paymentOrder.getAmount() != null && refundMoney.compareTo(paymentOrder.getAmount()) > 0) {
            throw new BizException("退款金额不能超过支付金额");
        }
        paymentOrder.setStatus(5);
        paymentOrderService.updateById(paymentOrder);
        if (paymentOrder.getBillId() != null) {
            BillOrder billOrder = billOrderService.getById(paymentOrder.getBillId());
            if (billOrder != null) {
                billOrder.setStatus(5);
                billOrderService.updateById(billOrder);
            }
        }
    }
}
