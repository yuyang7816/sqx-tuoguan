package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.HomeworkReviewMapper;
import com.sqx.app.hosting.db.service.IHomeworkReviewService;
import com.sqx.app.hosting.domain.entity.HomeworkReview;
import org.springframework.stereotype.Service;



/**
 * Homework Review 数据服务实现。
 */
@Service
public class IHomeworkReviewServiceImpl extends ServiceImpl<HomeworkReviewMapper, HomeworkReview> implements IHomeworkReviewService {
}
