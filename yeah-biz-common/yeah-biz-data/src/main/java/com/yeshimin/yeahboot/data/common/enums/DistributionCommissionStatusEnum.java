package com.yeshimin.yeahboot.data.common.enums;

import com.yeshimin.yeahboot.common.common.enums.base.IValueEnum;
import lombok.Getter;

/**
 * 店铺分销佣金状态
 */
@Getter
public enum DistributionCommissionStatusEnum implements IValueEnum {

    WAIT_ORDER("1", "待订单完成"),
    PENDING("2", "待结算"),
    PAYING("3", "打款中"),
    SETTLED("4", "已打款"),
    CANCELED("5", "已取消");

    private final String value;
    private final String desc;

    DistributionCommissionStatusEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    public static DistributionCommissionStatusEnum of(String value) {
        for (DistributionCommissionStatusEnum e : DistributionCommissionStatusEnum.values()) {
            if (e.getValue().equals(value)) {
                return e;
            }
        }
        return null;
    }
}
