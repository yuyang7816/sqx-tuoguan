package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.StudentPickupAuthorizationMapper;
import com.sqx.app.hosting.db.service.IStudentPickupAuthorizationService;
import com.sqx.app.hosting.domain.entity.StudentPickupAuthorization;
import org.springframework.stereotype.Service;



/**
 * Student Pickup Authorization 数据服务实现。
 */
@Service
public class IStudentPickupAuthorizationServiceImpl extends ServiceImpl<StudentPickupAuthorizationMapper, StudentPickupAuthorization> implements IStudentPickupAuthorizationService {
}
