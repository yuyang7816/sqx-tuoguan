package com.sqx.app.hosting.auth.service;

import com.sqx.app.hosting.domain.entity.ParentProfile;
import com.sqx.app.hosting.domain.entity.TeacherProfile;

import java.util.List;

/**
 * 托管账号创建与维护服务（手机号即账号，默认密码为手机号）。
 */
public interface HostingAccountService {

    /**
     * 创建或更新教师账号（管理端调用）。
     */
    TeacherProfile createOrUpdateTeacher(String phone, String name, Long institutionId, Long campusId,
                                         List<Long> campusIds, String jobNo, String avatar, Integer status);

    /**
     * 确保家长账号存在（教师/管理端添加学员时调用），返回家长用户ID。
     */
    Long ensureParentAccount(String phone, String name, String relation, String avatar);

    /**
     * 关联学员与家长。
     */
    void bindStudentParent(Long studentId, Long parentUserId, String relation, boolean primary);

    /**
     * 同步学员主家长信息（管理端/教师端新增或修改学员时调用）。
     */
    void syncStudentPrimaryParent(Long studentId, String phone, String name, String relation, String avatar);

    /**
     * 更新学员主家长头像。
     */
    void updatePrimaryParentAvatar(Long studentId, String avatar);

    /**
     * 重置密码为手机号（MD5）。
     */
    void resetPasswordToPhone(String phone);

    /**
     * 启用/停用教师账号。
     */
    void updateTeacherStatus(Long teacherProfileId, Integer status);

    /**
     * 管理端创建家长账号。
     */
    ParentProfile createParent(String phone, String name);

    /**
     * 首次缴费录入后开通家长登录资格。
     */
    void enableParentLogin(Long parentUserId);
}
