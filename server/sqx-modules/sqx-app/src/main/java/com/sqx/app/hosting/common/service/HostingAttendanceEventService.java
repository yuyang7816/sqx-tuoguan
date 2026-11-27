package com.sqx.app.hosting.common.service;

import com.sqx.app.hosting.domain.vo.AttendanceDailyEventVo;
import com.sqx.app.hosting.domain.vo.AttendanceHistoryVo;
import com.sqx.app.hosting.enums.AttendanceEventType;
import com.sqx.app.hosting.enums.HostingRoleType;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * 学员每日事件服务。
 */
public interface HostingAttendanceEventService {

    void record(Long studentId, Long classId, LocalDate eventDate, AttendanceEventType eventType,
                String title, String content, String bizType, Long bizId,
                Long operatorUserId, HostingRoleType operatorRole);

    List<AttendanceDailyEventVo> listEvents(Long studentId, LocalDate eventDate);

    List<AttendanceHistoryVo> listHistory(Long studentId, int limit);

    /**
     * 查询历史考勤，可排除指定日期（如当天，避免与详情顶部重复）。
     */
    List<AttendanceHistoryVo> listHistory(Long studentId, int limit, LocalDate excludeDate);

    int countMonthAttendanceDays(Long studentId, YearMonth month);

    int countTotalAttendanceDays(Long studentId);
}
