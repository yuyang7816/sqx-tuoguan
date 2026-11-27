package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.TeacherClassRelationMapper;
import com.sqx.app.hosting.db.service.ITeacherClassRelationService;
import com.sqx.app.hosting.domain.entity.TeacherClassRelation;
import org.springframework.stereotype.Service;



/**
 * Teacher Class Relation 数据服务实现。
 */
@Service
public class ITeacherClassRelationServiceImpl extends ServiceImpl<TeacherClassRelationMapper, TeacherClassRelation> implements ITeacherClassRelationService {
}
