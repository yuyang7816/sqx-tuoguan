package com.sqx.app.base.map.enums;

import org.apache.commons.lang3.StringUtils;

/**
 * 地图平台编码。
 * <p>
 * sys_config.map_platform 存数字：1 腾讯 / 2 天地图 / 3 谷歌；
 * 同时兼容历史字符串：tencent / tianditu / google / amap。
 *
 * @author chengming
 * @since 2025/8/11
 */
public enum MapPlatformCodeEnums {

    TENCENT("tencent", "1", "腾讯地图"),
    TIANDITU("tianditu", "2", "天地图"),
    GOOGLE("google", "3", "谷歌地图"),
    AMAP("amap", "4", "高德地图");

    private final String code;
    private final String numberCode;
    private final String name;

    MapPlatformCodeEnums(String code, String numberCode, String name) {
        this.code = code;
        this.numberCode = numberCode;
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public String getNumberCode() {
        return numberCode;
    }

    public String getName() {
        return name;
    }

    /**
     * 将配置值（数字或字符串）解析为工厂注册用的 code
     */
    public static String resolveFactoryCode(String raw) {
        if (StringUtils.isBlank(raw)) {
            return null;
        }
        String value = raw.trim();
        for (MapPlatformCodeEnums item : values()) {
            if (item.code.equalsIgnoreCase(value) || item.numberCode.equals(value)) {
                return item.code;
            }
        }
        return value;
    }
}
