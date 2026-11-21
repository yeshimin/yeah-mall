package com.yeshimin.yeahboot.data.common.enums;

import com.yeshimin.yeahboot.common.common.enums.base.IValueEnum;
import lombok.Getter;

/**
 * 订单售后类型枚举
 */
@Getter
public enum RefundTypeEnum implements IValueEnum {

    REFUND_ONLY("1", "仅退款"),
    RETURN_REFUND("2", "退货退款");

    private final String value;
    private final String desc;

    RefundTypeEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    public static RefundTypeEnum of(String value) {
        for (RefundTypeEnum e : RefundTypeEnum.values()) {
            if (e.getValue().equals(value)) {
                return e;
            }
        }
        return null;
    }
}