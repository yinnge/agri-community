package com.agri.common.enums;

import lombok.Getter;

@Getter
public enum QuestionStatus {
    UNSOLVED(0, "待解决"),
    SOLVED(1, "已解决"),
    CLOSED(2, "已关闭");

    private final int code;
    private final String desc;

    QuestionStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}