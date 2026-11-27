package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.OrgClassMapper;
import com.sqx.app.hosting.db.service.IOrgClassService;
import com.sqx.app.hosting.domain.entity.OrgClass;
import org.springframework.stereotype.Service;



/**
 * Org Class 数据服务实现。
 */
@Service
public class IOrgClassServiceImpl extends ServiceImpl<OrgClassMapper, OrgClass> implements IOrgClassService {
}
