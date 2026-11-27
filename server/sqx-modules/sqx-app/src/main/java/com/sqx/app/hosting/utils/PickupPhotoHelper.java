package com.sqx.app.hosting.utils;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 接送核验照片处理工具。
 */
public final class PickupPhotoHelper {

    private PickupPhotoHelper() {
    }

    /**
     * 合并 photoUrls 与 photoUrl（支持逗号分隔多图）为去重列表。
     */
    public static List<String> mergePhotos(List<String> photoUrls, String photoUrl) {
        LinkedHashSet<String> merged = new LinkedHashSet<>();
        if (CollectionUtils.isNotEmpty(photoUrls)) {
            photoUrls.stream()
                    .filter(StringUtils::isNotBlank)
                    .map(String::trim)
                    .forEach(merged::add);
        }
        if (StringUtils.isNotBlank(photoUrl)) {
            String trimmed = photoUrl.trim();
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                try {
                    List<String> parsed = JSON.parseObject(trimmed, new TypeReference<List<String>>() {
                    });
                    if (CollectionUtils.isNotEmpty(parsed)) {
                        parsed.stream().filter(StringUtils::isNotBlank).map(String::trim).forEach(merged::add);
                    }
                } catch (Exception ignored) {
                    merged.add(trimmed);
                }
            } else {
                for (String item : trimmed.split(",")) {
                    if (StringUtils.isNotBlank(item)) {
                        merged.add(item.trim());
                    }
                }
            }
        }
        return new ArrayList<>(merged);
    }

    /**
     * 序列化全部照片为 JSON 数组字符串。
     */
    public static String toJson(List<String> photos) {
        if (CollectionUtils.isEmpty(photos)) {
            return "[]";
        }
        return JSON.toJSONString(photos);
    }

    /**
     * 从 photo_urls / photo_url 字段解析全部照片。
     */
    public static List<String> parsePhotos(String photoUrls, String photoUrl) {
        List<String> fromUrls = parseJsonOrCsv(photoUrls);
        if (CollectionUtils.isNotEmpty(fromUrls)) {
            return fromUrls;
        }
        return parseJsonOrCsv(photoUrl);
    }

    private static List<String> parseJsonOrCsv(String raw) {
        if (StringUtils.isBlank(raw)) {
            return new ArrayList<>();
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
            try {
                List<String> parsed = JSON.parseObject(trimmed, new TypeReference<List<String>>() {
                });
                if (CollectionUtils.isNotEmpty(parsed)) {
                    List<String> result = new ArrayList<>();
                    parsed.stream().filter(StringUtils::isNotBlank).map(String::trim).forEach(result::add);
                    return result;
                }
            } catch (Exception ignored) {
                // fall through
            }
        }
        List<String> result = new ArrayList<>();
        for (String item : trimmed.split(",")) {
            if (StringUtils.isNotBlank(item)) {
                result.add(item.trim());
            }
        }
        return result;
    }
}
