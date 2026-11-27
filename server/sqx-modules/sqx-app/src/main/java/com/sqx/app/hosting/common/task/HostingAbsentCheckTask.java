package com.sqx.app.hosting.common.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sqx.app.hosting.common.service.HostingAttendanceBizService;
import com.sqx.app.hosting.common.service.HostingClassScheduleService;
import com.sqx.app.hosting.common.service.HostingStudentStatusService;
import com.sqx.app.hosting.db.service.IOrgClassService;
import com.sqx.app.hosting.db.service.IStudentClassRelationService;
import com.sqx.app.hosting.db.service.IStudentProfileService;
import com.sqx.app.hosting.domain.entity.AttendanceRecord;
import com.sqx.app.hosting.domain.entity.LeaveRequest;
import com.sqx.app.hosting.domain.entity.OrgClass;
import com.sqx.app.hosting.domain.entity.StudentClassRelation;
import com.sqx.app.hosting.domain.entity.StudentProfile;
import com.sqx.app.hosting.enums.AttendanceStatus;
import com.sqx.app.hosting.enums.ClassStatus;
import com.sqx.app.hosting.enums.StudentStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 缺勤自动检测任务：超过班级上课时间未签到且未请假则标记缺勤。
 */
@Slf4j
@Component
public class HostingAbsentCheckTask {

    @Resource
    private IOrgClassService orgClassService;
    @Resource
    private IStudentClassRelationService studentClassRelationService;
    @Resource
    private IStudentProfileService studentProfileService;
    @Resource
    private HostingClassScheduleService hostingClassScheduleService;
    @Resource
    private HostingStudentStatusService hostingStudentStatusService;
    @Resource
    private HostingAttendanceBizService hostingAttendanceBizService;

    @Scheduled(cron = "0 */10 6-22 * * ?")
    public void checkAbsent() {
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();
        List<OrgClass> classes = orgClassService.list(new LambdaQueryWrapper<OrgClass>()
                .eq(OrgClass::getStatus, ClassStatus.ENABLED.getCode()));
        for (OrgClass clazz : classes) {
            if (!hostingClassScheduleService.isPastCheckinDeadline(clazz.getId(), now)) {
                continue;
            }
            List<StudentClassRelation> relations = studentClassRelationService.list(
                    new LambdaQueryWrapper<StudentClassRelation>()
                            .eq(StudentClassRelation::getClassId, clazz.getId())
                            .eq(StudentClassRelation::getStatus, 1));
            for (StudentClassRelation relation : relations) {
                StudentProfile student = studentProfileService.getById(relation.getStudentId());
                if (student == null || !hostingStudentStatusService.hasActiveContract(student.getId())) {
                    continue;
                }
                AttendanceRecord attendance = hostingStudentStatusService.getTodayAttendance(student.getId(), today);
                LeaveRequest leave = hostingStudentStatusService.getPendingLeave(student.getId(), today);
                StudentStatus status = hostingStudentStatusService.resolve(student, today, attendance, leave);
                if (status == StudentStatus.PENDING_CHECKIN || status == StudentStatus.ABSENT) {
                    if (attendance == null || AttendanceStatus.PENDING.getCode().equals(attendance.getStatus())) {
                        hostingAttendanceBizService.markAbsent(student, clazz.getId(), today);
                    }
                }
            }
        }
    }
}
