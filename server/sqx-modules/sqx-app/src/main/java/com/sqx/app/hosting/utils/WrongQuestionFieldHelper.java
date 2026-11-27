package com.sqx.app.hosting.utils;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.sqx.app.hosting.constants.HostingConstant;
import com.sqx.app.hosting.domain.entity.WrongQuestion;
import org.apache.commons.lang3.StringUtils;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 错题动态字段读写与列映射。
 */
public final class WrongQuestionFieldHelper {

    private static final Set<String> RESERVED_DICT_TYPES = Collections.singleton(
            HostingConstant.ERROR_BOOK_FIELD_REGISTRY_TYPE
    );

    private WrongQuestionFieldHelper() {
    }

    public static boolean isErrorBookOptionType(String type) {
        return StringUtils.isNotBlank(type)
                && type.startsWith(HostingConstant.ERROR_BOOK_FIELD_PREFIX)
                && !RESERVED_DICT_TYPES.contains(type);
    }

    public static String toFieldKey(String dictType) {
        if (StringUtils.isBlank(dictType)) {
            return "";
        }
        if (!dictType.startsWith(HostingConstant.ERROR_BOOK_FIELD_PREFIX)) {
            return dictType;
        }
        return dictType.substring(HostingConstant.ERROR_BOOK_FIELD_PREFIX.length());
    }

    public static void applyFieldValues(WrongQuestion question, Map<String, String> fieldValues) {
        if (fieldValues == null || fieldValues.isEmpty()) {
            return;
        }
        Map<String, String> extFields = new LinkedHashMap<>();
        fieldValues.forEach((fieldKey, value) -> {
            if (StringUtils.isBlank(fieldKey) || StringUtils.isBlank(value)) {
                return;
            }
            switch (fieldKey) {
                case "subject":
                    question.setSubject(value);
                    break;
                case "grade":
                    question.setGrade(value);
                    break;
                case "question_type":
                    question.setQuestionType(value);
                    break;
                case "knowledge_point":
                    question.setKnowledgePoint(value);
                    break;
                case "wrong_reason":
                    question.setWrongReason(value);
                    break;
                case "source":
                    question.setSource(value);
                    break;
                default:
                    extFields.put(fieldKey, value);
                    break;
            }
        });
        if (extFields.isEmpty()) {
            question.setExtFields(null);
            return;
        }
        question.setExtFields(JSON.toJSONString(extFields));
    }

    public static Map<String, String> extractFieldValues(WrongQuestion question) {
        Map<String, String> values = new LinkedHashMap<>();
        putIfPresent(values, "subject", question.getSubject());
        putIfPresent(values, "grade", question.getGrade());
        putIfPresent(values, "question_type", question.getQuestionType());
        putIfPresent(values, "knowledge_point", question.getKnowledgePoint());
        putIfPresent(values, "wrong_reason", question.getWrongReason());
        putIfPresent(values, "source", question.getSource());
        if (StringUtils.isNotBlank(question.getExtFields())) {
            Map<String, String> extFields = JSON.parseObject(question.getExtFields(),
                    new TypeReference<Map<String, String>>() {
                    });
            if (extFields != null) {
                extFields.forEach((key, value) -> {
                    if (StringUtils.isNotBlank(key) && StringUtils.isNotBlank(value)) {
                        values.put(key, value);
                    }
                });
            }
        }
        return values;
    }

    public static Map<String, String> mergeLegacyFields(Map<String, String> fieldValues,
                                                        String subject,
                                                        String grade,
                                                        String questionType,
                                                        String knowledgePoint,
                                                        String wrongReason,
                                                        String source) {
        Map<String, String> merged = fieldValues == null ? new LinkedHashMap<>() : new LinkedHashMap<>(fieldValues);
        putIfBlank(merged, "subject", subject);
        putIfBlank(merged, "grade", grade);
        putIfBlank(merged, "question_type", questionType);
        putIfBlank(merged, "knowledge_point", knowledgePoint);
        putIfBlank(merged, "wrong_reason", wrongReason);
        putIfBlank(merged, "source", source);
        return merged;
    }

    /**
     * hosting_config.config_type → 错题本 fieldKey
     */
    public static String configTypeToFieldKey(String configType) {
        if (StringUtils.isBlank(configType)) {
            return "";
        }
        switch (configType) {
            case HostingConstant.CONFIG_TYPE_SUBJECT:
                return "subject";
            case HostingConstant.CONFIG_TYPE_GRADE:
                return "grade";
            case HostingConstant.CONFIG_TYPE_QUESTION_TYPE:
                return "question_type";
            case HostingConstant.CONFIG_TYPE_KNOWLEDGE:
                return "knowledge_point";
            case HostingConstant.CONFIG_TYPE_WRONG_REASON:
                return "wrong_reason";
            case HostingConstant.CONFIG_TYPE_SOURCE:
                return "source";
            default:
                return configType;
        }
    }

    public static String configTypeLabel(String configType) {
        if (StringUtils.isBlank(configType)) {
            return "";
        }
        switch (configType) {
            case HostingConstant.CONFIG_TYPE_SUBJECT:
                return "学科";
            case HostingConstant.CONFIG_TYPE_GRADE:
                return "年级";
            case HostingConstant.CONFIG_TYPE_QUESTION_TYPE:
                return "题型";
            case HostingConstant.CONFIG_TYPE_KNOWLEDGE:
                return "知识点";
            case HostingConstant.CONFIG_TYPE_WRONG_REASON:
                return "错误原因";
            case HostingConstant.CONFIG_TYPE_SOURCE:
                return "来源";
            default:
                return configType;
        }
    }

    private static void putIfPresent(Map<String, String> target, String key, String value) {
        if (StringUtils.isNotBlank(value)) {
            target.put(key, value);
        }
    }

    private static void putIfBlank(Map<String, String> target, String key, String value) {
        if (StringUtils.isBlank(target.get(key)) && StringUtils.isNotBlank(value)) {
            target.put(key, value);
        }
    }
}
