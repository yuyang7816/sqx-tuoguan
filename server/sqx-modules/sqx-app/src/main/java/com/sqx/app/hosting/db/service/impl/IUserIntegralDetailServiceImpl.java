package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.UserIntegralDetailMapper;
import com.sqx.app.hosting.db.service.IUserIntegralDetailService;
import com.sqx.app.hosting.domain.entity.UserIntegralDetail;
import org.springframework.stereotype.Service;



/**
 * User Integral Detail 数据服务实现。
 */
@Service
public class IUserIntegralDetailServiceImpl extends ServiceImpl<UserIntegralDetailMapper, UserIntegralDetail> implements IUserIntegralDetailService {
}
