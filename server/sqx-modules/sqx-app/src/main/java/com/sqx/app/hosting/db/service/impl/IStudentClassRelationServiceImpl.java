package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.StudentClassRelationMapper;
import com.sqx.app.hosting.db.service.IStudentClassRelationService;
import com.sqx.app.hosting.domain.entity.StudentClassRelation;
import org.springframework.stereotype.Service;



/**
 * Student Class Relation 数据服务实现。
 */
@Service
public class IStudentClassRelationServiceImpl extends ServiceImpl<StudentClassRelationMapper, StudentClassRelation> implements IStudentClassRelationService {
}
