package com.sqx.app.hosting.utils;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.app.hosting.common.service.HostingStudentStatusService;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.db.service.IStudentClassRelationService;
import com.sqx.app.hosting.db.service.IStudentProfileService;
import com.sqx.app.hosting.domain.entity.AttendanceRecord;
import com.sqx.app.hosting.domain.entity.LeaveRequest;
import com.sqx.app.hosting.domain.entity.StudentClassRelation;
import com.sqx.app.hosting.domain.entity.StudentProfile;
import com.sqx.app.hosting.enums.StudentStatus;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 作业下发学员筛选：已缴费且当日未缺勤、未请假。
 */
@Component
public class HomeworkEligibleStudentHelper {

    @Resource
    private IStudentClassRelationService iStudentClassRelationService;
    @Resource
    private IStudentProfileService iStudentProfileService;
    @Resource
    private HostingStudentStatusService hostingStudentStatusService;

    public List<Long> listEligibleClassStudentIds(Long classId) {
        return listEligibleClassStudentIds(classId, LocalDate.now());
    }

    public List<Long> listEligibleClassStudentIds(Long classId, LocalDate date) {
        if (classId == null) {
            return new ArrayList<>();
        }
        List<Long> studentIds = iStudentClassRelationService.list(new LambdaQueryWrapper<StudentClassRelation>()
                        .eq(StudentClassRelation::getClassId, classId)
                        .eq(StudentClassRelation::getStatus, HostingConstant.STATUS_NORMAL))
                .stream()
                .map(StudentClassRelation::getStudentId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        return filterEligibleStudentIds(studentIds, date);
    }

    public List<Long> filterEligibleStudentIds(List<Long> studentIds, LocalDate date) {
        if (CollectionUtils.isEmpty(studentIds)) {
            return new ArrayList<>();
        }
        LocalDate targetDate = date != null ? date : LocalDate.now();
        Map<Long, StudentProfile> profileMap = iStudentProfileService.listByIds(studentIds).stream()
                .collect(Collectors.toMap(StudentProfile::getId, item -> item, (left, right) -> left));
        return studentIds.stream()
                .filter(studentId -> isEligible(profileMap.get(studentId), targetDate))
                .distinct()
                .collect(Collectors.toList());
    }

    public boolean isEligible(StudentProfile student, LocalDate date) {
        if (student == null || student.getId() == null) {
            return false;
        }
        if (!hostingStudentStatusService.hasActiveContract(student.getId())) {
            return false;
        }
        if (hostingStudentStatusService.hasUnpaidBill(student.getId())) {
            return false;
        }
        LocalDate targetDate = date != null ? date : LocalDate.now();
        AttendanceRecord attendance = hostingStudentStatusService.getTodayAttendance(student.getId(), targetDate);
        LeaveRequest pendingLeave = hostingStudentStatusService.getPendingLeave(student.getId(), targetDate);
        StudentStatus status = hostingStudentStatusService.resolve(student, targetDate, attendance, pendingLeave);
        return status != StudentStatus.ABSENT
                && status != StudentStatus.ON_LEAVE
                && status != StudentStatus.LEAVE_PENDING
                && status != StudentStatus.NOT_ENROLLED
                && status != StudentStatus.UNPAID;
    }
}
