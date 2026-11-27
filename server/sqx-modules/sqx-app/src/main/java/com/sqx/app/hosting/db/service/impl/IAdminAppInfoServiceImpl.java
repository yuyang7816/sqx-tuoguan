package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.AdminAppInfoMapper;
import com.sqx.app.hosting.db.service.IAdminAppInfoService;
import com.sqx.app.hosting.domain.entity.AdminAppInfo;
import org.springframework.stereotype.Service;

@Service
public class IAdminAppInfoServiceImpl extends ServiceImpl<AdminAppInfoMapper, AdminAppInfo> implements IAdminAppInfoService {
}
