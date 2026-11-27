package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.StudentProfileMapper;
import com.sqx.app.hosting.db.service.IStudentProfileService;
import com.sqx.app.hosting.domain.entity.StudentProfile;
import org.springframework.stereotype.Service;



/**
 * Student Profile 数据服务实现。
 */
@Service
public class IStudentProfileServiceImpl extends ServiceImpl<StudentProfileMapper, StudentProfile> implements IStudentProfileService {
}
