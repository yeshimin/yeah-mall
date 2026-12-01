package com.yeshimin.yeahboot.data.common.enums;

import com.yeshimin.yeahboot.common.common.enums.base.IValueEnum;
import lombok.Getter;

/**
 * App 订单支付方式。
 */
@Getter
public enum PaymentMethodEnum implements IValueEnum {

    JSAPI("JSAPI", "微信小程序支付"),
    WX_H5("WX_H5", "微信 H5 支付"),
    MOCK("MOCK", "模拟支付");

    private final String value;
    private final String desc;

    PaymentMethodEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    public static PaymentMethodEnum of(String value) {
        for (PaymentMethodEnum item : values()) {
            if (item.getValue().equals(value)) {
                return item;
            }
        }
        return null;
    }
}
