package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.WrongQuestionStudentMapper;
import com.sqx.app.hosting.db.service.IWrongQuestionStudentService;
import com.sqx.app.hosting.domain.entity.WrongQuestionStudent;
import org.springframework.stereotype.Service;



/**
 * Wrong Question Student 数据服务实现。
 */
@Service
public class IWrongQuestionStudentServiceImpl extends ServiceImpl<WrongQuestionStudentMapper, WrongQuestionStudent> implements IWrongQuestionStudentService {
}
