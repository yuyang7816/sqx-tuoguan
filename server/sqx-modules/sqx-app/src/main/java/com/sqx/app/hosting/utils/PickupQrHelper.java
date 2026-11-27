package com.sqx.app.hosting.utils;

import org.apache.commons.lang3.StringUtils;

/**
 * 离托接送二维码编解码。
 * 格式：SQX_PICKUP|v1|{pickupRequestId}|{studentId}|{guardianId}|{token}
 */
public final class PickupQrHelper {

    public static final String PREFIX = "SQX_PICKUP";
    public static final String VERSION = "v1";

    private PickupQrHelper() {
    }

    public static String encode(Long pickupRequestId, Long studentId, Long guardianId, String token) {
        return String.join("|",
                PREFIX,
                VERSION,
                String.valueOf(pickupRequestId == null ? 0 : pickupRequestId),
                String.valueOf(studentId == null ? 0 : studentId),
                String.valueOf(guardianId == null ? 0 : guardianId),
                StringUtils.defaultString(token));
    }

    public static Parsed decode(String raw) {
        if (StringUtils.isBlank(raw)) {
            return null;
        }
        String text = raw.trim();
        String[] parts = text.split("\\|");
        if (parts.length < 5 || !PREFIX.equals(parts[0])) {
            return null;
        }
        Parsed parsed = new Parsed();
        parsed.raw = text;
        parsed.version = parts.length > 1 ? parts[1] : "";
        parsed.pickupRequestId = parseLong(parts.length > 2 ? parts[2] : null);
        parsed.studentId = parseLong(parts.length > 3 ? parts[3] : null);
        parsed.guardianId = parseLong(parts.length > 4 ? parts[4] : null);
        parsed.token = parts.length > 5 ? parts[5] : "";
        return parsed;
    }

    private static Long parseLong(String value) {
        if (StringUtils.isBlank(value) || "0".equals(value) || "null".equalsIgnoreCase(value)) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    public static class Parsed {
        public String raw;
        public String version;
        public Long pickupRequestId;
        public Long studentId;
        public Long guardianId;
        public String token;
    }
}
