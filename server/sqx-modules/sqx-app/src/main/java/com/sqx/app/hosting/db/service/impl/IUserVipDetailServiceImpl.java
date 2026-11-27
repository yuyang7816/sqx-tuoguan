package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.UserVipDetailMapper;
import com.sqx.app.hosting.db.service.IUserVipDetailService;
import com.sqx.app.hosting.domain.entity.UserVipDetail;
import org.springframework.stereotype.Service;

/**
 * UserVipDetail 数据服务实现。
 */
@Service
public class IUserVipDetailServiceImpl extends ServiceImpl<UserVipDetailMapper, UserVipDetail> implements IUserVipDetailService {
}
