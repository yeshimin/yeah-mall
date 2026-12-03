package com.yeshimin.yeahboot.data.common.enums;

import lombok.Getter;

@Getter
public enum PaymentChannelReviewStatusEnum {

    DRAFT("DRAFT", "草稿"),
    PENDING("PENDING", "待审核"),
    APPROVED("APPROVED", "已通过"),
    REJECTED("REJECTED", "已驳回");

    private final String value;
    private final String desc;

    PaymentChannelReviewStatusEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }
}