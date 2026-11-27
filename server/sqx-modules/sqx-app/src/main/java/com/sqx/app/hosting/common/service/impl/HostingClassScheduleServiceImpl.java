package com.sqx.app.hosting.common.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.app.hosting.common.service.HostingClassScheduleService;
import com.sqx.app.hosting.db.service.IOrgClassScheduleService;
import com.sqx.app.hosting.domain.entity.OrgClassSchedule;
import com.sqx.app.hosting.domain.vo.ClassScheduleVo;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 班级课表服务实现。
 */
@Service
public class HostingClassScheduleServiceImpl implements HostingClassScheduleService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    @Resource
    private IOrgClassScheduleService orgClassScheduleService;

    @Override
    public OrgClassSchedule getSchedule(Long classId, LocalDate date) {
        if (classId == null || date == null) {
            return null;
        }
        int weekday = date.getDayOfWeek().getValue();
        return orgClassScheduleService.getOne(new LambdaQueryWrapper<OrgClassSchedule>()
                .eq(OrgClassSchedule::getClassId, classId)
                .eq(OrgClassSchedule::getWeekday, weekday)
                .eq(OrgClassSchedule::getStatus, 1)
                .last("limit 1"));
    }

    @Override
    public List<ClassScheduleVo> listByClassId(Long classId) {
        if (classId == null) {
            return new ArrayList<>();
        }
        List<OrgClassSchedule> list = orgClassScheduleService.list(new LambdaQueryWrapper<OrgClassSchedule>()
                .eq(OrgClassSchedule::getClassId, classId)
                .orderByAsc(OrgClassSchedule::getWeekday));
        return list.stream().map(this::toVo).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveSchedules(Long classId, List<ClassScheduleVo> schedules) {
        if (classId == null) {
            return;
        }
        orgClassScheduleService.remove(new LambdaQueryWrapper<OrgClassSchedule>()
                .eq(OrgClassSchedule::getClassId, classId));
        if (CollectionUtils.isEmpty(schedules)) {
            return;
        }
        for (ClassScheduleVo item : schedules) {
            OrgClassSchedule entity = new OrgClassSchedule();
            entity.setClassId(classId);
            entity.setWeekday(item.getWeekday());
            entity.setClassStartTime(parseTime(item.getClassStartTime()));
            entity.setClassEndTime(parseTime(item.getClassEndTime()));
            entity.setPickupDeadlineTime(parseTime(item.getPickupDeadlineTime()));
            entity.setOvertimeMinutes(item.getOvertimeMinutes() == null ? 15 : item.getOvertimeMinutes());
            entity.setStatus(item.getStatus() == null ? 1 : item.getStatus());
            orgClassScheduleService.save(entity);
        }
    }

    @Override
    public int calculateOvertimeMinutes(Long classId, LocalDateTime checkoutTime) {
        if (classId == null || checkoutTime == null) {
            return 0;
        }
        OrgClassSchedule schedule = getSchedule(classId, checkoutTime.toLocalDate());
        if (schedule == null || schedule.getPickupDeadlineTime() == null) {
            return 0;
        }
        LocalDateTime deadline = LocalDateTime.of(checkoutTime.toLocalDate(), schedule.getPickupDeadlineTime());
        if (!checkoutTime.isAfter(deadline)) {
            return 0;
        }
        long minutes = Duration.between(deadline, checkoutTime).toMinutes();
        int threshold = schedule.getOvertimeMinutes() == null ? 0 : schedule.getOvertimeMinutes();
        return minutes > threshold ? (int) minutes : 0;
    }

    @Override
    public boolean isPastCheckinDeadline(Long classId, LocalDateTime now) {
        OrgClassSchedule schedule = getSchedule(classId, now.toLocalDate());
        if (schedule == null || schedule.getClassStartTime() == null) {
            return false;
        }
        LocalDateTime start = LocalDateTime.of(now.toLocalDate(), schedule.getClassStartTime());
        return now.isAfter(start);
    }

    @Override
    public boolean isBeforeClassStart(Long classId, LocalDateTime now) {
        OrgClassSchedule schedule = getSchedule(classId, now.toLocalDate());
        if (schedule == null || schedule.getClassStartTime() == null) {
            return true;
        }
        LocalDateTime start = LocalDateTime.of(now.toLocalDate(), schedule.getClassStartTime());
        return now.isBefore(start);
    }

    @Override
    public boolean isDuringClassTime(Long classId, LocalDateTime now) {
        OrgClassSchedule schedule = getSchedule(classId, now.toLocalDate());
        if (schedule == null || schedule.getClassStartTime() == null) {
            return false;
        }
        LocalDateTime start = LocalDateTime.of(now.toLocalDate(), schedule.getClassStartTime());
        LocalDateTime end = schedule.getClassEndTime() == null
                ? start
                : LocalDateTime.of(now.toLocalDate(), schedule.getClassEndTime());
        return !now.isBefore(start) && !now.isAfter(end);
    }

    @Override
    public boolean isPastClassEnd(Long classId, LocalDateTime now) {
        OrgClassSchedule schedule = getSchedule(classId, now.toLocalDate());
        if (schedule == null || schedule.getClassEndTime() == null) {
            return isPastCheckinDeadline(classId, now);
        }
        LocalDateTime end = LocalDateTime.of(now.toLocalDate(), schedule.getClassEndTime());
        return now.isAfter(end);
    }

    private ClassScheduleVo toVo(OrgClassSchedule entity) {
        ClassScheduleVo vo = new ClassScheduleVo();
        BeanUtils.copyProperties(entity, vo);
        if (entity.getClassStartTime() != null) {
            vo.setClassStartTime(entity.getClassStartTime().format(TIME_FORMATTER));
        }
        if (entity.getClassEndTime() != null) {
            vo.setClassEndTime(entity.getClassEndTime().format(TIME_FORMATTER));
        }
        if (entity.getPickupDeadlineTime() != null) {
            vo.setPickupDeadlineTime(entity.getPickupDeadlineTime().format(TIME_FORMATTER));
        }
        return vo;
    }

    private LocalTime parseTime(String value) {
        if (StringUtils.isBlank(value)) {
            return null;
        }
        String normalized = value.length() == 5 ? value + ":00" : value;
        return LocalTime.parse(normalized, TIME_FORMATTER);
    }
}
