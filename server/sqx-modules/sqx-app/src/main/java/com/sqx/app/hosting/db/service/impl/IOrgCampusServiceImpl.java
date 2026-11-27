package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.OrgCampusMapper;
import com.sqx.app.hosting.db.service.IOrgCampusService;
import com.sqx.app.hosting.domain.entity.OrgCampus;
import org.springframework.stereotype.Service;



/**
 * Org Campus 数据服务实现。
 */
@Service
public class IOrgCampusServiceImpl extends ServiceImpl<OrgCampusMapper, OrgCampus> implements IOrgCampusService {
}
