package com.sqx.app.hosting.utils;

import net.sourceforge.pinyin4j.PinyinHelper;
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType;
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat;
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType;
import net.sourceforge.pinyin4j.format.exception.BadHanyuPinyinOutputFormatCombination;
import org.apache.commons.lang3.StringUtils;

/**
 * 姓名首字母工具（用于学员列表分组）。
 */
public final class HostingNameInitialHelper {

    private static final HanyuPinyinOutputFormat PINYIN_FORMAT = new HanyuPinyinOutputFormat();

    static {
        PINYIN_FORMAT.setCaseType(HanyuPinyinCaseType.UPPERCASE);
        PINYIN_FORMAT.setToneType(HanyuPinyinToneType.WITHOUT_TONE);
    }

    private HostingNameInitialHelper() {
    }

    public static String resolveInitial(String name) {
        if (StringUtils.isBlank(name)) {
            return "#";
        }
        char first = name.trim().charAt(0);
        if ((first >= 'A' && first <= 'Z') || (first >= 'a' && first <= 'z')) {
            return String.valueOf(Character.toUpperCase(first));
        }
        if (first >= '0' && first <= '9') {
            return "#";
        }
        try {
            String[] pinyinArray = PinyinHelper.toHanyuPinyinStringArray(first, PINYIN_FORMAT);
            if (pinyinArray != null && pinyinArray.length > 0 && StringUtils.isNotBlank(pinyinArray[0])) {
                return String.valueOf(Character.toUpperCase(pinyinArray[0].charAt(0)));
            }
        } catch (BadHanyuPinyinOutputFormatCombination ignored) {
            // fall through
        }
        return "#";
    }
}
