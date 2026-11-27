package com.sqx.app.hosting.common.service;

import com.sqx.app.hosting.domain.entity.AttendanceRecord;
import com.sqx.app.hosting.domain.entity.StudentProfile;

import java.time.LocalDate;

/**
 * 考勤业务联动服务。
 */
public interface HostingAttendanceBizService {

    AttendanceRecord checkIn(StudentProfile student, Long classId, Long teacherUserId, LocalDate date);

    AttendanceRecord checkOut(StudentProfile student, Long classId, Long operatorUserId, LocalDate date,
                              Integer operatorRole, boolean parentOperate);

    AttendanceRecord markLeave(StudentProfile student, Long classId, Long teacherUserId, LocalDate date,
                               Long leaveRequestId, Integer leaveType);

    AttendanceRecord markAbsent(StudentProfile student, Long classId, LocalDate date);
}
