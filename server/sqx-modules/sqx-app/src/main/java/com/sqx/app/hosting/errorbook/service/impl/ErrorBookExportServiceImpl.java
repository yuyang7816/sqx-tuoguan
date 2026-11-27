package com.sqx.app.hosting.errorbook.service.impl;

import com.sqx.app.hosting.domain.bo.WrongQuestionExportBo;
import com.sqx.app.hosting.domain.bo.WrongQuestionSameBo;
import com.sqx.app.hosting.domain.vo.ErrorBookExportVo;
import com.sqx.app.hosting.domain.vo.SameQuestionVo;
import com.sqx.app.hosting.domain.vo.StudentBriefVo;
import com.sqx.app.hosting.domain.vo.WrongQuestionVo;
import com.sqx.app.hosting.errorbook.service.ErrorBookExportService;
import com.sqx.app.hosting.errorbook.service.TeacherErrorBookService;
import com.sqx.app.hosting.utils.BytesMultipartFile;
import com.sqx.common.core.exception.BizException;
import com.sqx.common.file.domain.UploadRes;
import com.sqx.common.file.factory.FileStorageFactory;
import com.sqx.common.file.storage.IFileStorage;
import com.sqx.common.redis.utils.ConfigUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ErrorBookExportServiceImpl implements ErrorBookExportService {

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Resource
    private TeacherErrorBookService teacherErrorBookService;

    @Override
    public ErrorBookExportVo export(WrongQuestionExportBo bo) {
        WrongQuestionVo detail = teacherErrorBookService.detail(bo.getWrongQuestionId(), null);
        return exportWithDetail(detail, bo);
    }

    @Override
    public ErrorBookExportVo exportWithDetail(WrongQuestionVo detail, WrongQuestionExportBo bo) {
        if (detail == null || detail.getId() == null) {
            throw new BizException("错题不存在");
        }
        String exportType = StringUtils.lowerCase(StringUtils.trimToEmpty(bo.getExportType()));
        String html;
        String filePrefix;
        if ("same".equals(exportType)) {
            List<SameQuestionVo> sameQuestions = resolveSameQuestions(bo);
            html = buildSameHtml(detail, sameQuestions);
            filePrefix = "same_exam";
        } else if ("retry".equals(exportType)) {
            html = buildRetryHtml(detail);
            filePrefix = "retry_workbook";
        } else {
            throw new BizException("不支持的导出类型");
        }
        String fileName = filePrefix + "_" + detail.getId() + "_" + FILE_TIME.format(LocalDateTime.now()) + ".html";
        String fileUrl = null;
        try {
            fileUrl = uploadHtml(fileName, html);
        } catch (Exception e) {
            log.warn("export html upload failed, return htmlContent only, wrongQuestionId={}", detail.getId(), e);
        }
        ErrorBookExportVo vo = new ErrorBookExportVo();
        vo.setFileName(fileName);
        vo.setFileUrl(fileUrl);
        vo.setPrintUrl(fileUrl);
        vo.setHtmlContent(html);
        return vo;
    }

    /**
     * 优先使用前端已生成的同款题；否则仅本地相似题（不二次调 AI），避免导出接口卡住。
     */
    private List<SameQuestionVo> resolveSameQuestions(WrongQuestionExportBo bo) {
        if (CollectionUtils.isNotEmpty(bo.getSameQuestions())) {
            return bo.getSameQuestions();
        }
        WrongQuestionSameBo sameBo = new WrongQuestionSameBo();
        sameBo.setWrongQuestionId(bo.getWrongQuestionId());
        sameBo.setLimit(bo.getLimit());
        sameBo.setSkipAi(Boolean.TRUE);
        try {
            List<SameQuestionVo> local = teacherErrorBookService.sameList(sameBo);
            return local == null ? Collections.emptyList() : local;
        } catch (Exception e) {
            log.warn("load local same questions for export failed, wrongQuestionId={}", bo.getWrongQuestionId(), e);
            return Collections.emptyList();
        }
    }

    private String uploadHtml(String fileName, String html) {
        try {
            byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
            MultipartFile multipartFile = new BytesMultipartFile("file", fileName, "text/html;charset=UTF-8", bytes);
            String fileStorageType = ConfigUtil.getConfigValue("file_storage_type");
            IFileStorage fileStorage = FileStorageFactory.getFileStorage(fileStorageType);
            UploadRes uploadRes = fileStorage.upload(multipartFile);
            if (uploadRes == null || StringUtils.isBlank(uploadRes.getPath())) {
                throw new BizException("导出文件上传失败");
            }
            return uploadRes.getPath();
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.error("upload html export failed, fileName={}", fileName, e);
            throw new BizException("导出文件上传失败");
        }
    }

    private String buildRetryHtml(WrongQuestionVo detail) {
        StringBuilder body = new StringBuilder();
        body.append("<section class=\"question\">");
        body.append("<h2>错题重练</h2>");
        appendMeta(body, detail);
        appendQuestionBlock(body, detail.getTitle(), detail.getImageUrls(), null, null, true);
        body.append("</section>");
        return wrapHtml("错题重练本 - " + safeText(detail.getTitle()), body.toString());
    }

    private String buildSameHtml(WrongQuestionVo source, List<SameQuestionVo> sameQuestions) {
        StringBuilder body = new StringBuilder();
        body.append("<section class=\"question source\">");
        body.append("<h2>原题</h2>");
        appendMeta(body, source);
        appendQuestionBlock(body, source.getTitle(), source.getImageUrls(), source.getCorrectAnswer(), source.getAnalysis(), false);
        body.append("</section>");
        if (CollectionUtils.isEmpty(sameQuestions)) {
            body.append("<p class=\"empty\">暂无同款考题，请稍后重试。</p>");
        } else {
            int index = 1;
            for (SameQuestionVo item : sameQuestions) {
                body.append("<section class=\"question\">");
                body.append("<h2>同款考题 ").append(index++).append("</h2>");
                appendQuestionBlock(body, item.getTitle(), item.getImageUrls(), item.getCorrectAnswer(), item.getAnalysis(), true);
                body.append("</section>");
            }
        }
        return wrapHtml("同款考题 - " + safeText(source.getTitle()), body.toString());
    }

    private void appendMeta(StringBuilder body, WrongQuestionVo detail) {
        body.append("<div class=\"meta\">");
        appendMetaLine(body, "科目", detail.getSubject());
        appendMetaLine(body, "年级", detail.getGrade());
        appendMetaLine(body, "题型", detail.getQuestionType());
        appendMetaLine(body, "知识点", detail.getKnowledgePoint());
        appendMetaLine(body, "错因", detail.getWrongReason());
        appendMetaLine(body, "来源", detail.getSource());
        if (CollectionUtils.isNotEmpty(detail.getStudents())) {
            String names = detail.getStudents().stream()
                    .map(StudentBriefVo::getName)
                    .filter(StringUtils::isNotBlank)
                    .collect(Collectors.joining("、"));
            appendMetaLine(body, "关联学员", names);
        }
        body.append("</div>");
    }

    private void appendMetaLine(StringBuilder body, String label, String value) {
        if (StringUtils.isBlank(value)) {
            return;
        }
        body.append("<p><span class=\"label\">").append(escape(label)).append("：</span>")
                .append(escape(value)).append("</p>");
    }

    private void appendQuestionBlock(StringBuilder body, String title, String imageUrls, String answer, String analysis, boolean hideAnswer) {
        body.append("<div class=\"stem\">").append(escape(StringUtils.defaultIfBlank(title, "（无题干）"))).append("</div>");
        if (StringUtils.isNotBlank(imageUrls)) {
            for (String url : imageUrls.split(",")) {
                String imageUrl = StringUtils.trimToEmpty(url);
                if (StringUtils.isNotBlank(imageUrl)) {
                    body.append("<img class=\"question-img\" src=\"").append(escapeAttr(imageUrl)).append("\" alt=\"题目图片\"/>");
                }
            }
        }
        if (!hideAnswer) {
            if (StringUtils.isNotBlank(answer)) {
                body.append("<div class=\"answer\"><span class=\"label\">参考答案：</span>").append(escape(answer)).append("</div>");
            }
            if (StringUtils.isNotBlank(analysis)) {
                body.append("<div class=\"analysis\"><span class=\"label\">解析：</span>").append(escape(analysis)).append("</div>");
            }
        } else {
            body.append("<div class=\"blank-area\">作答区</div>");
        }
    }

    private String wrapHtml(String pageTitle, String bodyContent) {
        // 不自动 window.print()，避免小程序/App web-view 白屏或异常；由用户主动打印
        return "<!DOCTYPE html><html lang=\"zh-CN\"><head><meta charset=\"UTF-8\"/>"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"/>"
                + "<title>" + escape(pageTitle) + "</title>"
                + "<style>"
                + "body{font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,'PingFang SC','Microsoft YaHei',sans-serif;"
                + "color:#1f2937;line-height:1.7;padding:24px;max-width:860px;margin:0 auto;background:#fff;}"
                + "h1{font-size:22px;margin:0 0 16px;}"
                + "h2{font-size:18px;margin:0 0 12px;color:#ff8d46;}"
                + ".meta{font-size:14px;color:#667085;margin-bottom:16px;}"
                + ".meta p{margin:4px 0;}"
                + ".label{color:#98a2b3;}"
                + ".question{border:1px solid #eef2f7;border-radius:12px;padding:18px;margin-bottom:18px;page-break-inside:avoid;}"
                + ".question.source{background:#fff9f4;}"
                + ".stem{font-size:16px;font-weight:600;margin-bottom:12px;white-space:pre-wrap;}"
                + ".question-img{max-width:100%;margin:12px 0;border-radius:8px;}"
                + ".answer,.analysis{margin-top:12px;font-size:15px;white-space:pre-wrap;}"
                + ".blank-area{min-height:120px;border:1px dashed #d0d5dd;border-radius:8px;margin-top:16px;}"
                + ".empty{color:#98a2b3;}"
                + "@media print{body{padding:0;} .question{break-inside:avoid;}}"
                + "</style></head><body>"
                + "<h1>" + escape(pageTitle) + "</h1>"
                + bodyContent
                + "</body></html>";
    }

    private String safeText(String text) {
        return StringUtils.defaultIfBlank(text, "未命名");
    }

    private String escape(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }

    private String escapeAttr(String text) {
        return escape(text).replace("'", "&#39;");
    }
}
