package com.sqx.app.hosting.common.service;

import com.sqx.app.hosting.domain.entity.OrgClassSchedule;
import com.sqx.app.hosting.domain.vo.ClassScheduleVo;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 班级课表服务。
 */
public interface HostingClassScheduleService {

    OrgClassSchedule getSchedule(Long classId, LocalDate date);

    List<ClassScheduleVo> listByClassId(Long classId);

    void saveSchedules(Long classId, List<ClassScheduleVo> schedules);

    int calculateOvertimeMinutes(Long classId, LocalDateTime checkoutTime);

    boolean isPastCheckinDeadline(Long classId, LocalDateTime now);

    boolean isBeforeClassStart(Long classId, LocalDateTime now);

    boolean isDuringClassTime(Long classId, LocalDateTime now);

    boolean isPastClassEnd(Long classId, LocalDateTime now);
}
