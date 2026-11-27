package com.sqx.app.hosting.utils;

import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 作业附件解析工具。
 */
public final class HomeworkAttachmentUtil {

    private HomeworkAttachmentUtil() {
    }

    public static String resolveSampleAudioUrl(String attachmentUrls) {
        if (StringUtils.isBlank(attachmentUrls)) {
            return "";
        }
        String[] parts = attachmentUrls.split(",");
        for (String part : parts) {
            String url = part == null ? "" : part.trim();
            if (StringUtils.isBlank(url)) {
                continue;
            }
            String lower = url.toLowerCase();
            if (lower.contains(".mp3") || lower.contains(".m4a") || lower.contains(".wav")
                    || lower.contains(".aac") || lower.contains(".ogg")) {
                return url;
            }
        }
        return "";
    }

    public static String resolveSampleVideoUrl(String attachmentUrls) {
        if (StringUtils.isBlank(attachmentUrls)) {
            return "";
        }
        for (String part : attachmentUrls.split(",")) {
            String url = part == null ? "" : part.trim();
            if (StringUtils.isBlank(url)) {
                continue;
            }
            String lower = url.toLowerCase();
            if (lower.contains(".mp4") || lower.contains(".mov") || lower.contains(".avi")
                    || lower.contains(".m4v") || lower.contains(".webm")) {
                return url;
            }
        }
        return "";
    }

    public static List<String> resolveImageUrls(String attachmentUrls) {
        if (StringUtils.isBlank(attachmentUrls)) {
            return new ArrayList<>();
        }
        List<String> images = new ArrayList<>();
        for (String part : attachmentUrls.split(",")) {
            String url = part == null ? "" : part.trim();
            if (StringUtils.isBlank(url)) {
                continue;
            }
            String lower = url.toLowerCase();
            if (lower.contains(".mp3") || lower.contains(".m4a") || lower.contains(".wav")
                    || lower.contains(".aac") || lower.contains(".ogg")
                    || lower.contains(".mp4") || lower.contains(".mov") || lower.contains(".avi")
                    || lower.contains(".m4v")) {
                continue;
            }
            images.add(url);
        }
        return images;
    }
}
