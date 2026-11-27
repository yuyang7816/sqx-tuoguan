package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.HomeworkTaskMapper;
import com.sqx.app.hosting.db.service.IHomeworkTaskService;
import com.sqx.app.hosting.domain.entity.HomeworkTask;
import org.springframework.stereotype.Service;



/**
 * Homework Task 数据服务实现。
 */
@Service
public class IHomeworkTaskServiceImpl extends ServiceImpl<HomeworkTaskMapper, HomeworkTask> implements IHomeworkTaskService {
}
