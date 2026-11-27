package com.sqx.app.hosting.auth.service;

/**
 * 托管端登录资格校验服务。
 */
public interface HostingLoginEligibilityService {

    /**
     * 校验手机号是否具备对应端登录资格，不通过则抛出业务异常。
     */
    void validateLoginEligibility(String phone, Integer roleType);

    /**
     * 家长端：手机号是否关联至少一名有效学员。
     */
    boolean hasActiveStudent(String phone);
}
