package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.StudentGuardianMapper;
import com.sqx.app.hosting.db.service.IStudentGuardianService;
import com.sqx.app.hosting.domain.entity.StudentGuardian;
import org.springframework.stereotype.Service;



/**
 * Student Guardian 数据服务实现。
 */
@Service
public class IStudentGuardianServiceImpl extends ServiceImpl<StudentGuardianMapper, StudentGuardian> implements IStudentGuardianService {
}
