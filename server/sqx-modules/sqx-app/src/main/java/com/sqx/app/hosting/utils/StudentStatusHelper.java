package com.sqx.app.hosting.utils;

import com.sqx.app.hosting.enums.AttendanceStatus;
import com.sqx.app.hosting.enums.StudentStatus;

/**
 * 学员状态与考勤记录状态转换。
 */
public final class StudentStatusHelper {

    private StudentStatusHelper() {
    }

    public static StudentStatus fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (StudentStatus item : StudentStatus.values()) {
            if (item.getCode().equals(code)) {
                return item;
            }
        }
        return null;
    }

    public static Integer toAttendanceStatus(StudentStatus studentStatus) {
        if (studentStatus == null) {
            return null;
        }
        switch (studentStatus) {
            case PENDING_CHECKIN:
                return AttendanceStatus.PENDING.getCode();
            case CHECKED_IN:
            case OVERTIME:
                return AttendanceStatus.CHECKED_IN.getCode();
            case CHECKED_OUT:
                return AttendanceStatus.CHECKED_OUT.getCode();
            case LEAVE_PENDING:
            case ON_LEAVE:
                return AttendanceStatus.LEAVE.getCode();
            case ABSENT:
                return AttendanceStatus.ABSENT.getCode();
            default:
                return null;
        }
    }

    public static boolean isSaveable(StudentStatus studentStatus) {
        return studentStatus == StudentStatus.PENDING_CHECKIN
                || studentStatus == StudentStatus.CHECKED_IN
                || studentStatus == StudentStatus.CHECKED_OUT
                || studentStatus == StudentStatus.LEAVE_PENDING
                || studentStatus == StudentStatus.ON_LEAVE
                || studentStatus == StudentStatus.ABSENT
                || studentStatus == StudentStatus.OVERTIME;
    }
}
