package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.OrgClassScheduleMapper;
import com.sqx.app.hosting.db.service.IOrgClassScheduleService;
import com.sqx.app.hosting.domain.entity.OrgClassSchedule;
import org.springframework.stereotype.Service;

/**
 * Org Class Schedule 数据服务实现。
 */
@Service
public class IOrgClassScheduleServiceImpl extends ServiceImpl<OrgClassScheduleMapper, OrgClassSchedule>
        implements IOrgClassScheduleService {
}
