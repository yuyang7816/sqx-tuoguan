package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.TeacherCampusMapper;
import com.sqx.app.hosting.db.service.ITeacherCampusService;
import com.sqx.app.hosting.domain.entity.TeacherCampus;
import org.springframework.stereotype.Service;

/**
 * 教师校区关系数据服务实现。
 */
@Service
public class ITeacherCampusServiceImpl extends ServiceImpl<TeacherCampusMapper, TeacherCampus> implements ITeacherCampusService {
}
