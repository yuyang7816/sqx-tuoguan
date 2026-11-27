package com.sqx.app.hosting.admin.utils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public final class AdminHostingConvertHelper {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private AdminHostingConvertHelper() {
    }

        /**
     * format Date Time
     */
public static String formatDateTime(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return dateTime.format(DATE_TIME_FORMATTER);
    }

        /**
     * admin Status
     */
public static Integer adminStatus(Integer dbStatus) {
        if (dbStatus == null) {
            return 0;
        }
        return Objects.equals(dbStatus, 1) ? 1 : 0;
    }

        /**
     * to Admin Status
     */
public static Integer toAdminStatus(Integer frontendStatus) {
        if (frontendStatus == null) {
            return 1;
        }
        return Objects.equals(frontendStatus, 1) ? 1 : 2;
    }
}
