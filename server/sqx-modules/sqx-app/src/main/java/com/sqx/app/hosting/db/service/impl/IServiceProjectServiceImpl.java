package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.ServiceProjectMapper;
import com.sqx.app.hosting.db.service.IServiceProjectService;
import com.sqx.app.hosting.domain.entity.ServiceProject;
import org.springframework.stereotype.Service;



/**
 * Service Project 数据服务实现。
 */
@Service
public class IServiceProjectServiceImpl extends ServiceImpl<ServiceProjectMapper, ServiceProject> implements IServiceProjectService {
}
