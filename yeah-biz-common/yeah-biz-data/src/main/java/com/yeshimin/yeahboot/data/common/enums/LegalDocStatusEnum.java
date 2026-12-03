package com.yeshimin.yeahboot.data.common.enums;

import lombok.Getter;

@Getter
public enum LegalDocStatusEnum {

    DRAFT("DRAFT", "草稿"),
    PUBLISHED("PUBLISHED", "已发布"),
    OFFLINE("OFFLINE", "已下线");

    private final String value;
    private final String desc;

    LegalDocStatusEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }
}