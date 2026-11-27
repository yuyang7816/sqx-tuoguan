package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.HostingConfigMapper;
import com.sqx.app.hosting.db.service.IHostingConfigService;
import com.sqx.app.hosting.domain.entity.HostingConfig;
import org.springframework.stereotype.Service;



/**
 * Hosting Config 数据服务实现。
 */
@Service
public class IHostingConfigServiceImpl extends ServiceImpl<HostingConfigMapper, HostingConfig> implements IHostingConfigService {
}
