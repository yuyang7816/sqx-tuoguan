package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.LeaveApprovalLogMapper;
import com.sqx.app.hosting.db.service.ILeaveApprovalLogService;
import com.sqx.app.hosting.domain.entity.LeaveApprovalLog;
import org.springframework.stereotype.Service;



/**
 * Leave Approval Log 数据服务实现。
 */
@Service
public class ILeaveApprovalLogServiceImpl extends ServiceImpl<LeaveApprovalLogMapper, LeaveApprovalLog> implements ILeaveApprovalLogService {
}
