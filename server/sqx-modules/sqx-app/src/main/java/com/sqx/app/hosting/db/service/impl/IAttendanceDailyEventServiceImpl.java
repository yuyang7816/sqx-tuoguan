package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.AttendanceDailyEventMapper;
import com.sqx.app.hosting.db.service.IAttendanceDailyEventService;
import com.sqx.app.hosting.domain.entity.AttendanceDailyEvent;
import org.springframework.stereotype.Service;

/**
 * Attendance Daily Event 数据服务实现。
 */
@Service
public class IAttendanceDailyEventServiceImpl extends ServiceImpl<AttendanceDailyEventMapper, AttendanceDailyEvent>
        implements IAttendanceDailyEventService {
}
