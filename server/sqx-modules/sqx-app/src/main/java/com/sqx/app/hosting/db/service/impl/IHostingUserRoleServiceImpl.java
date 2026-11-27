package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.HostingUserRoleMapper;
import com.sqx.app.hosting.db.service.IHostingUserRoleService;
import com.sqx.app.hosting.domain.entity.HostingUserRole;
import org.springframework.stereotype.Service;



/**
 * Hosting User Role 数据服务实现。
 */
@Service
public class IHostingUserRoleServiceImpl extends ServiceImpl<HostingUserRoleMapper, HostingUserRole> implements IHostingUserRoleService {
}
