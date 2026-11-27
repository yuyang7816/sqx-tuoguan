package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.TeacherProfileMapper;
import com.sqx.app.hosting.db.service.ITeacherProfileService;
import com.sqx.app.hosting.domain.entity.TeacherProfile;
import org.springframework.stereotype.Service;



/**
 * Teacher Profile 数据服务实现。
 */
@Service
public class ITeacherProfileServiceImpl extends ServiceImpl<TeacherProfileMapper, TeacherProfile> implements ITeacherProfileService {
}
