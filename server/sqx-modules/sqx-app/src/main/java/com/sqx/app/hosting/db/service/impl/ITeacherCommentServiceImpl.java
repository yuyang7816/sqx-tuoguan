package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.TeacherCommentMapper;
import com.sqx.app.hosting.db.service.ITeacherCommentService;
import com.sqx.app.hosting.domain.entity.TeacherComment;
import org.springframework.stereotype.Service;



/**
 * Teacher Comment 数据服务实现。
 */
@Service
public class ITeacherCommentServiceImpl extends ServiceImpl<TeacherCommentMapper, TeacherComment> implements ITeacherCommentService {
}
