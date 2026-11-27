package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.HostingAdminCampusMapper;
import com.sqx.app.hosting.db.service.IHostingAdminCampusService;
import com.sqx.app.hosting.domain.entity.HostingAdminCampus;
import org.springframework.stereotype.Service;

/**
 * 运营管理员校区权限数据服务实现。
 */
@Service
public class IHostingAdminCampusServiceImpl extends ServiceImpl<HostingAdminCampusMapper, HostingAdminCampus> implements IHostingAdminCampusService {
}
