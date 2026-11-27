package com.sqx.app.hosting.pickup.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.hosting.domain.bo.PickupBatchVerifyBo;
import com.sqx.app.hosting.domain.bo.PickupPageBo;
import com.sqx.app.hosting.domain.bo.PickupPendingPageBo;
import com.sqx.app.hosting.domain.bo.PickupVerifyBo;
import com.sqx.app.hosting.domain.bo.TeacherTempPickupBo;
import com.sqx.app.hosting.domain.vo.PickupDetailVo;
import com.sqx.app.hosting.domain.vo.PickupRecordVo;
import com.sqx.app.hosting.domain.vo.PickupVo;

/**
 * Teacher Pickup Service 服务接口。
 */
public interface TeacherPickupService {

    IPage<PickupVo> pending(PickupPendingPageBo bo);

    PickupRecordVo verify(PickupVerifyBo bo);

    void batchVerify(PickupBatchVerifyBo bo);

    IPage<PickupRecordVo> records(PickupPageBo bo);

    PickupDetailVo detail(Long pickupRequestId);

    PickupVo tempPickup(TeacherTempPickupBo bo);
}
