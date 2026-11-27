package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.AdminCityMapper;
import com.sqx.app.hosting.db.service.IAdminCityService;
import com.sqx.app.hosting.domain.entity.AdminCity;
import org.springframework.stereotype.Service;

@Service
public class IAdminCityServiceImpl extends ServiceImpl<AdminCityMapper, AdminCity> implements IAdminCityService {
}
