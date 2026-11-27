package com.sqx.app.hosting.attendance.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sqx.app.hosting.domain.bo.*;
import com.sqx.app.hosting.domain.vo.AttendanceVo;
import com.sqx.app.hosting.domain.vo.TeacherAttendanceListVo;



/**
 * Teacher Attendance Service 服务接口。
 */
public interface TeacherAttendanceService {

    TeacherAttendanceListVo classList(ClassDatePageBo bo);

    IPage<AttendanceVo> list(ClassDatePageBo bo);

    void sign(AttendanceSignBo bo);

    void batchSign(AttendanceBatchSignBo bo);

    void registerLeave(TeacherRegisterLeaveBo bo);

    AttendanceVo detail(AttendanceDetailBo bo);

    void save(AttendanceSaveBo bo);
}
