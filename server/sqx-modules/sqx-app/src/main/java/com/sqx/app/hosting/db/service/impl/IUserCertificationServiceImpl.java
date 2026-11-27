package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.UserCertificationMapper;
import com.sqx.app.hosting.db.service.IUserCertificationService;
import com.sqx.app.hosting.domain.entity.UserCertification;
import org.springframework.stereotype.Service;

/**
 * UserCertification 数据服务实现。
 */
@Service
public class IUserCertificationServiceImpl extends ServiceImpl<UserCertificationMapper, UserCertification> implements IUserCertificationService {
}
