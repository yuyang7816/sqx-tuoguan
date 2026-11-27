package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.HomeworkSubmissionFileMapper;
import com.sqx.app.hosting.db.service.IHomeworkSubmissionFileService;
import com.sqx.app.hosting.domain.entity.HomeworkSubmissionFile;
import org.springframework.stereotype.Service;



/**
 * Homework Submission File 数据服务实现。
 */
@Service
public class IHomeworkSubmissionFileServiceImpl extends ServiceImpl<HomeworkSubmissionFileMapper, HomeworkSubmissionFile> implements IHomeworkSubmissionFileService {
}
