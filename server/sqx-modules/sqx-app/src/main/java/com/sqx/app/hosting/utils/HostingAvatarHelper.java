package com.sqx.app.hosting.utils;

import com.sqx.app.base.utils.SysConfigUtil;
import com.sqx.app.hosting.constants.HostingSysConfigKeys;
import com.sqx.common.core.exception.BizException;
import org.apache.commons.lang3.StringUtils;

/**
 * 托管端头像工具：空头像时从 sys_config 读取 default_avatar。
 */
public final class HostingAvatarHelper {

    private HostingAvatarHelper() {
    }

    /**
     * 解析展示用头像，未上传时返回系统配置的默认头像。
     */
    public static String resolve(String avatar) {
        if (StringUtils.isNotBlank(avatar)) {
            return avatar;
        }
        try {
            String defaultAvatar = SysConfigUtil.getConfigValue(HostingSysConfigKeys.DEFAULT_AVATAR);
            return StringUtils.defaultString(defaultAvatar);
        } catch (BizException ignored) {
            return "";
        }
    }
}
