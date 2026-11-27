package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.AdminUserExtensionMapper;
import com.sqx.app.hosting.db.service.IAdminUserExtensionService;
import com.sqx.app.hosting.domain.entity.AdminUserExtension;
import org.springframework.stereotype.Service;

/**
 * AdminUserExtension 数据服务实现。
 */
@Service
public class IAdminUserExtensionServiceImpl extends ServiceImpl<AdminUserExtensionMapper, AdminUserExtension> implements IAdminUserExtensionService {
}
