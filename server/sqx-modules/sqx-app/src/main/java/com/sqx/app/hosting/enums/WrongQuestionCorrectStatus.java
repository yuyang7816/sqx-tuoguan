package com.sqx.app.hosting.enums;

import lombok.Getter;

/**
 * 错题订正状态（wrong_question_student.correct_status）。
 */
@Getter
public enum WrongQuestionCorrectStatus {
    PENDING(1, "待订正"),
    SUBMITTED(2, "已提交"),
    PASSED(3, "已通过"),
    REJECTED(4, "再订正");

    private final int code;
    private final String desc;

    WrongQuestionCorrectStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static WrongQuestionCorrectStatus of(Integer code) {
        if (code == null) {
            return PENDING;
        }
        for (WrongQuestionCorrectStatus item : values()) {
            if (item.code == code) {
                return item;
            }
        }
        return PENDING;
    }
}
