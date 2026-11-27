package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.OrgInstitutionMapper;
import com.sqx.app.hosting.db.service.IOrgInstitutionService;
import com.sqx.app.hosting.domain.entity.OrgInstitution;
import org.springframework.stereotype.Service;



/**
 * Org Institution 数据服务实现。
 */
@Service
public class IOrgInstitutionServiceImpl extends ServiceImpl<OrgInstitutionMapper, OrgInstitution> implements IOrgInstitutionService {
}
