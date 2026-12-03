package com.yeshimin.yeahboot.data.common.enums;

import lombok.Getter;

@Getter
public enum LegalDocTypeEnum {

    SERVICE_AGREEMENT("SERVICE_AGREEMENT", "服务协议"),
    PRIVACY_POLICY("PRIVACY_POLICY", "隐私政策"),
    ABOUT("ABOUT", "关于我们");

    private final String value;
    private final String desc;

    LegalDocTypeEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    public static LegalDocTypeEnum of(String value) {
        for (LegalDocTypeEnum item : values()) {
            if (item.value.equals(value)) {
                return item;
            }
        }
        return null;
    }
}