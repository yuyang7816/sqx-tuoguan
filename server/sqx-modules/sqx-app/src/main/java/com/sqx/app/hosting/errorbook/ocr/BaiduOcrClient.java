package com.sqx.app.hosting.errorbook.ocr;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.sqx.app.hosting.constants.HostingSysConfigKeys;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.core.exception.SqxException;
import com.sqx.system.db.service.ISysConfigService;
import okhttp3.*;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 百度 OCR 客户端（配置读取 sys_config）
 */
@Component
public class BaiduOcrClient {

    private static final MediaType FORM = MediaType.parse("application/x-www-form-urlencoded");
    private static final OkHttpClient HTTP_CLIENT = new OkHttpClient.Builder()
            .readTimeout(60, TimeUnit.SECONDS)
            .connectTimeout(15, TimeUnit.SECONDS)
            .build();

    private static final String DEFAULT_ACCURATE_URL = "https://aip.baidubce.com/rest/2.0/ocr/v1/accurate_basic";
    private static final String DEFAULT_TOKEN_URL = "https://aip.baidubce.com/oauth/2.0/token";

    @Resource
    private ISysConfigService sysConfigService;

    private volatile String cachedToken;
    private volatile long tokenExpireAt;
    private volatile String cachedApiKey;
    private volatile String cachedSecretKey;

    public List<String> recognizeLines(byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new BizException("图片内容为空");
        }
        String apiKey = requireConfig(HostingSysConfigKeys.BAIDU_OCR_API_KEY);
        String accurateUrl = configOrDefault(HostingSysConfigKeys.BAIDU_OCR_ACCURATE_URL, DEFAULT_ACCURATE_URL);
        String base64 = java.util.Base64.getEncoder().encodeToString(imageBytes);
        String encodedImage;
        try {
            encodedImage = URLEncoder.encode(base64, StandardCharsets.UTF_8.name());
        } catch (java.io.UnsupportedEncodingException e) {
            throw new BizException("图片编码失败");
        }
        String bodyText = "image=" + encodedImage
                + "&detect_direction=false&paragraph=false&probability=false&multidirectional_recognize=false";
        Request request = new Request.Builder()
                .url(accurateUrl + "?access_token=" + getAccessToken(apiKey))
                .post(RequestBody.create(FORM, bodyText))
                .addHeader("Content-Type", "application/x-www-form-urlencoded")
                .addHeader("Accept", "application/json")
                .build();
        try (Response response = HTTP_CLIENT.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new BizException("百度OCR调用失败");
            }
            JSONObject json = JSONObject.parseObject(response.body().string());
            if (json.containsKey("error_code")) {
                throw new BizException("百度OCR错误：" + json.getString("error_msg"));
            }
            JSONArray wordsResult = json.getJSONArray("words_result");
            List<String> lines = new ArrayList<>();
            if (wordsResult != null) {
                for (int i = 0; i < wordsResult.size(); i++) {
                    JSONObject item = wordsResult.getJSONObject(i);
                    if (item != null && StringUtils.isNotBlank(item.getString("words"))) {
                        lines.add(item.getString("words").trim());
                    }
                }
            }
            return lines;
        } catch (IOException e) {
            throw new BizException("百度OCR请求异常：" + e.getMessage());
        }
    }

    private synchronized String getAccessToken(String apiKey) {
        String secretKey = requireConfig(HostingSysConfigKeys.BAIDU_OCR_SECRET_KEY);
        if (StringUtils.isNotBlank(cachedToken)
                && System.currentTimeMillis() < tokenExpireAt
                && apiKey.equals(cachedApiKey)
                && secretKey.equals(cachedSecretKey)) {
            return cachedToken;
        }
        String tokenUrl = configOrDefault(HostingSysConfigKeys.BAIDU_OCR_TOKEN_URL, DEFAULT_TOKEN_URL);
        String bodyText = "grant_type=client_credentials&client_id=" + apiKey + "&client_secret=" + secretKey;
        Request request = new Request.Builder()
                .url(tokenUrl)
                .post(RequestBody.create(FORM, bodyText))
                .addHeader("Content-Type", "application/x-www-form-urlencoded")
                .build();
        try (Response response = HTTP_CLIENT.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new BizException("获取百度OCR Token失败");
            }
            JSONObject json = JSONObject.parseObject(response.body().string());
            String token = json.getString("access_token");
            if (StringUtils.isBlank(token)) {
                throw new BizException("百度OCR Token为空");
            }
            cachedToken = token;
            cachedApiKey = apiKey;
            cachedSecretKey = secretKey;
            long expiresIn = json.getLongValue("expires_in");
            tokenExpireAt = System.currentTimeMillis() + Math.max(60, expiresIn - 120) * 1000L;
            return cachedToken;
        } catch (IOException e) {
            throw new BizException("获取百度OCR Token异常：" + e.getMessage());
        }
    }

    private String requireConfig(String paramKey) {
        String value = configOrDefault(paramKey, null);
        if (StringUtils.isBlank(value)) {
            throw new BizException("系统配置未填写：" + paramKey + "，请在管理端系统配置中维护");
        }
        return value;
    }

    private String configOrDefault(String paramKey, String defaultValue) {
        try {
            String value = sysConfigService.getConfigValue(paramKey);
            return StringUtils.isNotBlank(value) ? value.trim() : defaultValue;
        } catch (SqxException | BizException ex) {
            return defaultValue;
        }
    }
}
