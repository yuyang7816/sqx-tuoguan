package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.LeaveRequestMapper;
import com.sqx.app.hosting.db.service.ILeaveRequestService;
import com.sqx.app.hosting.domain.entity.LeaveRequest;
import org.springframework.stereotype.Service;



/**
 * Leave Request 数据服务实现。
 */
@Service
public class ILeaveRequestServiceImpl extends ServiceImpl<LeaveRequestMapper, LeaveRequest> implements ILeaveRequestService {
}
