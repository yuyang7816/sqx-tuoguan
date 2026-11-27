package com.sqx.app.hosting.enums;

import lombok.Getter;



/**
 * Verify Method 枚举。
 */
@Getter
public enum VerifyMethod {
    QRCODE(1, "二维码"),
    FACE(2, "人工核验"),
    MANUAL(3, "人工核验"),
    TEMP_CODE(4, "临时授权码");
    private final Integer code;
    private final String desc;
    VerifyMethod(Integer code, String desc) { this.code = code; this.desc = desc; }
}
