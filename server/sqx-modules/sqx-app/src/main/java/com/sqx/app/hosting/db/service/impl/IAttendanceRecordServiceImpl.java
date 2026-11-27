package com.sqx.app.hosting.db.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sqx.app.hosting.db.mapper.AttendanceRecordMapper;
import com.sqx.app.hosting.db.service.IAttendanceRecordService;
import com.sqx.app.hosting.domain.entity.AttendanceRecord;
import org.springframework.stereotype.Service;



/**
 * Attendance Record 数据服务实现。
 */
@Service
public class IAttendanceRecordServiceImpl extends ServiceImpl<AttendanceRecordMapper, AttendanceRecord> implements IAttendanceRecordService {
}
