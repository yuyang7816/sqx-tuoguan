package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.WrongQuestionMapper;
import com.sqx.app.hosting.db.service.IWrongQuestionService;
import com.sqx.app.hosting.domain.entity.WrongQuestion;
import org.springframework.stereotype.Service;



/**
 * Wrong Question 数据服务实现。
 */
@Service
public class IWrongQuestionServiceImpl extends ServiceImpl<WrongQuestionMapper, WrongQuestion> implements IWrongQuestionService {
}
