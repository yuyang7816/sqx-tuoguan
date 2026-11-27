package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.AdminVipCardMapper;
import com.sqx.app.hosting.db.service.IAdminVipCardService;
import com.sqx.app.hosting.domain.entity.AdminVipCard;
import org.springframework.stereotype.Service;

/**
 * AdminVipCard 数据服务实现。
 */
@Service
public class IAdminVipCardServiceImpl extends ServiceImpl<AdminVipCardMapper, AdminVipCard> implements IAdminVipCardService {
}
