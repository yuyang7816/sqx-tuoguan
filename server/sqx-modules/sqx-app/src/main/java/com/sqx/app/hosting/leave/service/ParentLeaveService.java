package com.sqx.app.hosting.leave.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.hosting.domain.bo.LeaveApplyBo;
import com.sqx.app.hosting.domain.bo.ParentLeavePageBo;
import com.sqx.app.hosting.domain.vo.LeaveVo;

public interface ParentLeaveService {

    void apply(LeaveApplyBo bo);

    IPage<LeaveVo> list(ParentLeavePageBo bo);

    LeaveVo detail(Long leaveId);

    void cancel(Long leaveId);
}
