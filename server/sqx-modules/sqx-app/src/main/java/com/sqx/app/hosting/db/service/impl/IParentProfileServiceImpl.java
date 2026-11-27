package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.ParentProfileMapper;
import com.sqx.app.hosting.db.service.IParentProfileService;
import com.sqx.app.hosting.domain.entity.ParentProfile;
import org.springframework.stereotype.Service;



/**
 * Parent Profile 数据服务实现。
 */
@Service
public class IParentProfileServiceImpl extends ServiceImpl<ParentProfileMapper, ParentProfile> implements IParentProfileService {
}
