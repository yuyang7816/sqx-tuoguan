package com.sqx.app.hosting.utils;

import org.apache.commons.lang3.StringUtils;

/**
 * 托管手机号展示与默认昵称工具。
 */
public final class HostingPhoneHelper {

    private HostingPhoneHelper() {
    }

    /**
     * 手机号中间 4 位打码，用作未填写昵称时的默认展示名。
     * 例：13812345678 → 138****5678
     */
    public static String maskPhoneNickname(String phone) {
        if (StringUtils.isBlank(phone)) {
            return phone;
        }
        String trimmed = phone.trim();
        if (trimmed.length() < 7) {
            return trimmed;
        }
        if (trimmed.length() == 11) {
            return trimmed.substring(0, 3) + "****" + trimmed.substring(7);
        }
        int start = (trimmed.length() - 4) / 2;
        return trimmed.substring(0, start) + "****" + trimmed.substring(start + 4);
    }

    /**
     * 优先使用昵称；昵称为空时回退为脱敏手机号。
     */
    public static String resolveNickname(String name, String phone) {
        return StringUtils.defaultIfBlank(name, maskPhoneNickname(phone));
    }
}
