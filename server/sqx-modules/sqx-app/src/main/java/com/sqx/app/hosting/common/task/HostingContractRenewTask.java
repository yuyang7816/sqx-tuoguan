package com.sqx.app.hosting.common.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.app.hosting.db.service.IStudentContractService;
import com.sqx.app.hosting.domain.entity.StudentContract;
import com.sqx.app.hosting.payment.service.HostingRenewalBillService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;

/**
 * 合约到期前自动生成续费待缴账单。
 */
@Slf4j
@Component
public class HostingContractRenewTask {

    private static final int LEAD_DAYS = 14;
    private static final int CONTRACT_ACTIVE = 2;

    @Resource
    private IStudentContractService studentContractService;
    @Resource
    private HostingRenewalBillService hostingRenewalBillService;

    @Scheduled(cron = "0 0 2 * * ?")
    public void generateRenewalBills() {
        List<StudentContract> contracts = studentContractService.list(new LambdaQueryWrapper<StudentContract>()
                .eq(StudentContract::getStatus, CONTRACT_ACTIVE)
                .isNotNull(StudentContract::getExpireDate)
                .isNotNull(StudentContract::getPackageId));
        int created = 0;
        for (StudentContract contract : contracts) {
            try {
                if (hostingRenewalBillService.generateAutoRenewalBill(contract, LEAD_DAYS)) {
                    created++;
                }
            } catch (Exception e) {
                log.warn("Auto renewal bill failed, studentId={}, contractId={}",
                        contract.getStudentId(), contract.getId(), e);
            }
        }
        if (created > 0) {
            log.info("HostingContractRenewTask created {} renewal bills", created);
        }
    }
}
