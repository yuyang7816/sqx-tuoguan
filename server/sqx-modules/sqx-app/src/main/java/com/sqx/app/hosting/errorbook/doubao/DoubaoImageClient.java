package com.sqx.app.hosting.errorbook.doubao;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.sqx.app.hosting.constants.HostingSysConfigKeys;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.core.exception.SqxException;
import com.sqx.system.db.service.ISysConfigService;
import lombok.extern.slf4j.Slf4j;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 豆包 Seedream 图片生成客户端（配置读取 sys_config）
 */
@Component
@Slf4j
public class DoubaoImageClient {

    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
    private static final OkHttpClient HTTP_CLIENT = new OkHttpClient.Builder()
            .readTimeout(120, TimeUnit.SECONDS)
            .connectTimeout(15, TimeUnit.SECONDS)
            .build();

    private static final String DEFAULT_MODEL = "doubao-seedream-4-5-251128";
    private static final String DEFAULT_URL = "https://ark.cn-beijing.volces.com/api/v3/images/generations";

    @Resource
    private ISysConfigService sysConfigService;

    /**
     * 调用豆包图片生成接口，返回生成图片 URL 列表。
     */
    public List<String> generateImages(String prompt, List<String> referenceImageUrls, int maxImages) {
        if (StringUtils.isBlank(prompt)) {
            throw new BizException("图片生成提示词不能为空");
        }
        int safeMaxImages = Math.max(1, Math.min(maxImages, 15));
        String model = configOrDefault(HostingSysConfigKeys.DOUBAO_IMAGE_MODEL, DEFAULT_MODEL);
        String apiUrl = configOrDefault(HostingSysConfigKeys.DOUBAO_IMAGE_URL, DEFAULT_URL);
        String apiKey = requireConfig(HostingSysConfigKeys.HUOSHAN_KEY);

        JSONObject body = new JSONObject();
        body.put("model", model);
        body.put("prompt", prompt);
        if (CollectionUtils.isNotEmpty(referenceImageUrls)) {
            if (referenceImageUrls.size() == 1) {
                body.put("image", referenceImageUrls.get(0));
            } else {
                body.put("image", referenceImageUrls);
            }
        }
        body.put("size", "2K");
        body.put("sequential_image_generation", "auto");
        JSONObject sequentialOptions = new JSONObject();
        sequentialOptions.put("max_images", safeMaxImages);
        body.put("sequential_image_generation_options", sequentialOptions);
        body.put("response_format", "url");
        body.put("stream", false);
        body.put("watermark", false);

        Request request = new Request.Builder()
                .url(apiUrl)
                .post(RequestBody.create(JSON, body.toJSONString()))
                .addHeader("Authorization", "Bearer " + apiKey)
                .addHeader("Content-Type", "application/json")
                .build();
        try (Response response = HTTP_CLIENT.newCall(request).execute()) {
            String responseBody = response.body() == null ? "" : response.body().string();
            if (!response.isSuccessful()) {
                log.warn("Doubao image generation failed, status={}, body={}", response.code(), responseBody);
                throw new BizException("豆包图片生成失败");
            }
            return parseImageUrls(responseBody);
        } catch (IOException e) {
            log.warn("Doubao image generation request failed", e);
            throw new BizException("豆包图片生成请求异常");
        }
    }

    private List<String> parseImageUrls(String responseBody) {
        if (StringUtils.isBlank(responseBody)) {
            return Collections.emptyList();
        }
        JSONObject json = JSONObject.parseObject(responseBody);
        JSONArray data = json.getJSONArray("data");
        if (data == null || data.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> urls = new ArrayList<>();
        for (int i = 0; i < data.size(); i++) {
            JSONObject item = data.getJSONObject(i);
            if (item == null) {
                continue;
            }
            if (item.containsKey("error")) {
                log.warn("Doubao image item failed, error={}", item.getJSONObject("error"));
                continue;
            }
            String url = item.getString("url");
            if (StringUtils.isNotBlank(url)) {
                urls.add(url.trim());
            }
        }
        return urls;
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
