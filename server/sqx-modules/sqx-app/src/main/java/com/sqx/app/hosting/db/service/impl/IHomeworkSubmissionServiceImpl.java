package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.HomeworkSubmissionMapper;
import com.sqx.app.hosting.db.service.IHomeworkSubmissionService;
import com.sqx.app.hosting.domain.entity.HomeworkSubmission;
import org.springframework.stereotype.Service;



/**
 * Homework Submission 数据服务实现。
 */
@Service
public class IHomeworkSubmissionServiceImpl extends ServiceImpl<HomeworkSubmissionMapper, HomeworkSubmission> implements IHomeworkSubmissionService {
}
