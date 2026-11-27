package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.HostingMealMapper;
import com.sqx.app.hosting.db.service.IHostingMealService;
import com.sqx.app.hosting.domain.entity.HostingMeal;
import org.springframework.stereotype.Service;



/**
 * Hosting Meal 数据服务实现。
 */
@Service
public class IHostingMealServiceImpl extends ServiceImpl<HostingMealMapper, HostingMeal> implements IHostingMealService {
}
