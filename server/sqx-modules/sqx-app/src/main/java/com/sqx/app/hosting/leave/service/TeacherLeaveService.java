package com.sqx.app.hosting.leave.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.hosting.domain.bo.LeaveApproveBo;
import com.sqx.app.hosting.domain.bo.LeavePageBo;
import com.sqx.app.hosting.domain.vo.LeaveVo;



/**
 * Teacher Leave Service 服务接口。
 */
public interface TeacherLeaveService {

    IPage<LeaveVo> list(LeavePageBo bo);

    void approve(LeaveApproveBo bo);

    LeaveVo detail(Long leaveId);
}
