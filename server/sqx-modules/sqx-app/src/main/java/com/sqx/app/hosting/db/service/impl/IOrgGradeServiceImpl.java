package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.OrgGradeMapper;
import com.sqx.app.hosting.db.service.IOrgGradeService;
import com.sqx.app.hosting.domain.entity.OrgGrade;
import org.springframework.stereotype.Service;

/**
 * Org Grade 数据服务实现。
 */
@Service
public class IOrgGradeServiceImpl extends ServiceImpl<OrgGradeMapper, OrgGrade> implements IOrgGradeService {
}
