package com.sqx.app.hosting.payment.service;

import com.sqx.app.hosting.domain.entity.BillOrder;
import com.sqx.app.hosting.domain.entity.StudentContract;
import com.sqx.app.hosting.domain.vo.PackageDetailVo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 续费账单创建服务。
 */
public interface HostingRenewalBillService {

    String FEE_TYPE_RENEW = "续费";
    String FEE_TYPE_FIRST = "首次缴费";

    /**
     * 管理端录入续费待缴账单。
     */
    BillOrder recordRenewalBill(Long studentId, Long packageId, BigDecimal amount, BigDecimal discountAmount,
                                BigDecimal actualAmount, LocalDate serviceStartDate, LocalDate serviceEndDate,
                                String title, LocalDateTime deadline);

    /**
     * 合约到期前自动生成续费待缴账单（若尚不存在待缴续费单）。
     *
     * @return 是否新建了账单
     */
    boolean generateAutoRenewalBill(StudentContract contract, int leadDays);

    /**
     * 解析账单上记录的服务期。
     */
    LocalDate[] parseServicePeriod(BillOrder bill);

    /**
     * 家长端：查询学员可选套餐（首次开通或续费）。
     */
    List<PackageDetailVo> listParentRenewPackages(Long parentUserId, Long studentId);

    /**
     * 家长端：自选套餐生成待缴账单。
     * 无合约/未首次缴费时创建首次开通账单；已完成首次缴费后为续费账单。
     */
    BillOrder createParentSelfRenewBill(Long parentUserId, Long studentId, Long packageId);
}
