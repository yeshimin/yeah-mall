package com.yeshimin.yeahboot.data.common.enums;

import com.yeshimin.yeahboot.common.common.enums.base.IValueEnum;
import lombok.Getter;

/**
 * 补偿告警状态。
 */
@Getter
public enum CompensationAlertStatusEnum implements IValueEnum {

    NONE("NONE", "未告警"),
    SENT("SENT", "已发送"),
    SKIPPED("SKIPPED", "已抑制");

    /**
     * 枚举值
     */
    private final String value;

    /**
     * 枚举描述
     */
    private final String desc;

    CompensationAlertStatusEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }
}
