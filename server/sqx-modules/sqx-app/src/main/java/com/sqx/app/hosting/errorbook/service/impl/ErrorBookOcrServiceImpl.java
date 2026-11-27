package com.sqx.app.hosting.errorbook.service.impl;

import com.sqx.app.hosting.domain.bo.WrongQuestionOcrBo;
import com.sqx.app.hosting.domain.vo.WrongQuestionOcrVo;
import com.sqx.app.hosting.errorbook.ocr.BaiduOcrClient;
import com.sqx.app.hosting.errorbook.service.ErrorBookOcrService;
import com.sqx.app.hosting.utils.HostingContextHelper;
import com.sqx.common.core.exception.BizException;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class ErrorBookOcrServiceImpl implements ErrorBookOcrService {

    private static final OkHttpClient HTTP_CLIENT = new OkHttpClient.Builder()
            .readTimeout(30, TimeUnit.SECONDS)
            .connectTimeout(10, TimeUnit.SECONDS)
            .build();

    @Resource
    private HostingContextHelper hostingContextHelper;
    @Resource
    private BaiduOcrClient baiduOcrClient;

    @Override
    public WrongQuestionOcrVo recognize(WrongQuestionOcrBo bo) {
        hostingContextHelper.requireTeacher();
        if (StringUtils.isBlank(bo.getImageUrl())) {
            throw new BizException("imageUrl不能为空");
        }
        byte[] imageBytes = downloadImage(bo.getImageUrl().trim());
        List<String> lines = baiduOcrClient.recognizeLines(imageBytes);
        String rawText = lines.stream().collect(Collectors.joining("\n"));
        WrongQuestionOcrVo vo = new WrongQuestionOcrVo();
        vo.setImageUrl(bo.getImageUrl().trim());
        vo.setLines(lines);
        vo.setRawText(rawText);
        vo.setTitle(rawText);
        return vo;
    }

    private byte[] downloadImage(String imageUrl) {
        Request request = new Request.Builder().url(imageUrl).get().build();
        try (Response response = HTTP_CLIENT.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                throw new BizException("下载错题图片失败");
            }
            return response.body().bytes();
        } catch (Exception e) {
            throw new BizException("下载错题图片异常：" + e.getMessage());
        }
    }
}
