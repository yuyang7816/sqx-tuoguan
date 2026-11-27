package com.sqx.app.hosting.attendance.service;

import com.sqx.app.hosting.domain.bo.AttendanceDetailBo;
import com.sqx.app.hosting.domain.bo.AttendanceMonthBo;
import com.sqx.app.hosting.domain.vo.AttendanceVo;
import com.sqx.app.hosting.domain.vo.ParentAttendanceSummaryVo;

import java.util.List;



/**
 * Parent Attendance Service 服务接口。
 */
public interface ParentAttendanceService {

    List<AttendanceVo> list(AttendanceMonthBo bo);

    AttendanceVo detail(AttendanceDetailBo bo);

    ParentAttendanceSummaryVo summary(AttendanceMonthBo bo);
}
