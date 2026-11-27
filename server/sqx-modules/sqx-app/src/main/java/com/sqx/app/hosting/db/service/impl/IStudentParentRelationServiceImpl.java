package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.StudentParentRelationMapper;
import com.sqx.app.hosting.db.service.IStudentParentRelationService;
import com.sqx.app.hosting.domain.entity.StudentParentRelation;
import org.springframework.stereotype.Service;



/**
 * Student Parent Relation 数据服务实现。
 */
@Service
public class IStudentParentRelationServiceImpl extends ServiceImpl<StudentParentRelationMapper, StudentParentRelation> implements IStudentParentRelationService {
}
