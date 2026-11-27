package com.sqx.app.hosting.admin.utils;

import com.sqx.common.core.constant.Constant;
import com.sqx.common.shiro.model.AuthUser;
import org.apache.shiro.SecurityUtils;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 管理端数据权限辅助。
 * <p>
 * 校区维度的数据隔离已下线，菜单/按钮权限改由角色体系统一控制。
 */
@Component
public class AdminHostingPermissionHelper {

    /**
     * 是否总管理员（userId=1 或用户名为 admin）。
     */
    public boolean isSuperAdmin() {
        AuthUser user = currentUser();
        if (user == null) {
            return false;
        }
        return Objects.equals(user.getUserId(), (long) Constant.SUPER_ADMIN)
                || "admin".equalsIgnoreCase(user.getUsername());
    }

    /**
     * 获取当前管理员可管理的校区ID列表。
     * 已取消校区数据权限，恒返回空列表表示不做校区过滤。
     */
    public List<Long> getManagedCampusIds() {
        return Collections.emptyList();
    }

    /**
     * 校验校区访问权限（已废弃校区隔离，始终放行）。
     */
    public void validateCampusAccess(Long campusId) {
        // no-op: 权限由角色菜单/按钮控制
    }

    /**
     * 判断校区是否可访问（已废弃校区隔离，始终 true）。
     */
    public boolean canAccessCampus(Long campusId) {
        return true;
    }

    private AuthUser currentUser() {
        Object principal = SecurityUtils.getSubject().getPrincipal();
        if (principal instanceof AuthUser) {
            return (AuthUser) principal;
        }
        return null;
    }
}
