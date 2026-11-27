package com.sqx.app.hosting.constants;

/**
 * 托管模块 sys_config 配置键
 */
public final class HostingSysConfigKeys {

    public static final String BAIDU_OCR_APP_ID = "baidu_ocr_app_id";
    public static final String BAIDU_OCR_API_KEY = "baidu_ocr_api_key";
    public static final String BAIDU_OCR_SECRET_KEY = "baidu_ocr_secret_key";
    public static final String BAIDU_OCR_ACCURATE_URL = "baidu_ocr_accurate_url";
    public static final String BAIDU_OCR_TOKEN_URL = "baidu_ocr_token_url";

    /** 豆包图片生成模型 ID（同款考题） */
    public static final String DOUBAO_IMAGE_MODEL = "doubao_image_model";
    /** 豆包图片生成接口地址 */
    public static final String DOUBAO_IMAGE_URL = "doubao_image_url";
    /** 火山引擎 / 豆包 API Key */
    public static final String HUOSHAN_KEY = "huoshan_key";

    /** 默认头像（教师/家长未上传头像时使用） */
    public static final String DEFAULT_AVATAR = "default_avatar";

    /** 腾讯地图 JS API Key（管理端学校选点） */
    public static final String MAP_TENCENT_JS_KEY = "map_tencent_js_key";
    /** 高德地图 JS API Key（家长端导航地图等） */
    public static final String AMAP_JS_KEY = "amap_js_key";
    /** 高德地图安全密钥（可选） */
    public static final String AMAP_SECURITY_CODE = "amap_security_code";

    private HostingSysConfigKeys() {
    }
}
