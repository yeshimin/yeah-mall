package com.yeshimin.yeahboot.data.common.enums;

import lombok.Getter;

@Getter
public enum PaymentRouteLevelEnum {

    PLATFORM("PLATFORM", "平台"),
    MERCHANT("MERCHANT", "商家"),
    SHOP("SHOP", "店铺");

    private final String value;
    private final String desc;

    PaymentRouteLevelEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }
}