package com.yeshimin.yeahboot.data.common.enums;

import com.yeshimin.yeahboot.common.common.enums.base.IValueEnum;
import lombok.Getter;

/**
 * 补偿日志状态。
 */
@Getter
public enum CompensationLogStatusEnum implements IValueEnum {

    SUCCESS("SUCCESS", "成功"),
    FAILED("FAILED", "失败"),
    SKIPPED("SKIPPED", "跳过");

    /**
     * 枚举值
     */
    private final String value;

    /**
     * 枚举描述
     */
    private final String desc;

    CompensationLogStatusEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }
}
