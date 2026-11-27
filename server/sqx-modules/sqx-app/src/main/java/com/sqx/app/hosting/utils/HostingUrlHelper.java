package com.sqx.app.hosting.utils;

import com.fasterxml.jackson.databind.JsonNode;
import org.apache.commons.lang3.StringUtils;

/**
 * 从字符串或上传结果对象中解析 URL。
 */
public final class HostingUrlHelper {

    private static final String[] URL_KEYS = {"url", "fileUrl", "src", "path", "fullPath", "imageUrl"};

    private HostingUrlHelper() {
    }

    public static String resolveUrl(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isTextual()) {
            return StringUtils.trimToNull(node.asText());
        }
        if (node.isObject()) {
            for (String key : URL_KEYS) {
                JsonNode value = node.get(key);
                if (value != null && value.isTextual() && StringUtils.isNotBlank(value.asText())) {
                    return value.asText().trim();
                }
            }
        }
        return null;
    }

    public static String resolveUrl(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String) {
            return StringUtils.trimToNull((String) value);
        }
        return null;
    }
}
