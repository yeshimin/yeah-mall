package com.yeshimin.yeahboot.data.common.enums;

import com.yeshimin.yeahboot.common.common.enums.base.IValueEnum;
import lombok.Getter;

/**
 * 店铺分销漏斗事件类型
 */
@Getter
public enum DistributionEventTypeEnum implements IValueEnum {

    VISIT("visit", "访问"),
    REGISTER("register", "注册"),
    LOGIN("login", "登录"),
    ORDER("order", "下单"),
    COMPLETE("complete", "订单完成"),
    REFUND("refund", "退款");

    private final String value;
    private final String desc;

    DistributionEventTypeEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }
}
