package com.sqx.app.hosting.pickup.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.hosting.domain.bo.ParentPickupConfirmBo;
import com.sqx.app.hosting.domain.bo.ParentPickupQrBo;
import com.sqx.app.hosting.domain.bo.ParentPickupRequestBo;
import com.sqx.app.hosting.domain.bo.PickupPageBo;
import com.sqx.app.hosting.domain.vo.PickupQrVo;
import com.sqx.app.hosting.domain.vo.PickupRecordVo;

public interface ParentPickupService {

    PickupQrVo request(ParentPickupRequestBo bo);

    PickupQrVo qrCode(ParentPickupQrBo bo);

    void confirm(ParentPickupConfirmBo bo);

    IPage<PickupRecordVo> records(PickupPageBo bo);
}
