package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.HostingGroupMapper;
import com.sqx.app.hosting.db.service.IHostingGroupService;
import com.sqx.app.hosting.domain.entity.HostingGroup;
import org.springframework.stereotype.Service;



/**
 * Hosting Group 数据服务实现。
 */
@Service
public class IHostingGroupServiceImpl extends ServiceImpl<HostingGroupMapper, HostingGroup> implements IHostingGroupService {
}
