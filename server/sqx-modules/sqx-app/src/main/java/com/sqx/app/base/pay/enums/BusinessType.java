package com.sqx.app.base.pay.enums;

import com.sqx.common.core.exception.BizException;

import java.util.Objects;

/**
 * @author chengming
 * @since 2025/4/21
 * 支付业务类型
 */
public enum BusinessType {
    VIP("vip", "会员"),
    HOSTING_BILL("hosting_bill", "托管账单")
    ;

    private final String code;
    private final String desc;

    BusinessType(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

        /**
     * from Code
     */
public static BusinessType fromCode(String code) {
        for (BusinessType businessType : values()) {
            if (Objects.equals(businessType.getCode(), code)) {
                return businessType;
            }
        }

        throw new BizException("不支持的业务类型");
    }

        /**
     * get Code
     */
public String getCode() {
        return code;
    }

        /**
     * get Desc
     */
public String getDesc() {
        return desc;
    }
}
