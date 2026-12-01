package com.yeshimin.yeahboot.data.common.enums;

import com.yeshimin.yeahboot.common.common.enums.base.IValueEnum;
import lombok.Getter;

/**
 * 补偿日志类型。
 */
@Getter
public enum CompensationLogTypeEnum implements IValueEnum {

    JOB("JOB", "任务汇总"),
    ITEM("ITEM", "业务明细");

    /**
     * 枚举值
     */
    private final String value;

    /**
     * 枚举描述
     */
    private final String desc;

    CompensationLogTypeEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }
}
