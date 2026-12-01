package com.yeshimin.yeahboot.data.common.enums;

import com.yeshimin.yeahboot.common.common.enums.base.IValueEnum;
import lombok.Getter;

/**
 * 店铺分销佣金类型
 */
@Getter
public enum DistributionCommissionTypeEnum implements IValueEnum {

    NORMAL("1", "正常佣金"),
    CLAWBACK("2", "退款追回");

    private final String value;
    private final String desc;

    DistributionCommissionTypeEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    public static DistributionCommissionTypeEnum of(Integer value) {
        if (value == null) {
            return null;
        }
        for (DistributionCommissionTypeEnum e : DistributionCommissionTypeEnum.values()) {
            if (e.getValue().equals(String.valueOf(value))) {
                return e;
            }
        }
        return null;
    }
}
