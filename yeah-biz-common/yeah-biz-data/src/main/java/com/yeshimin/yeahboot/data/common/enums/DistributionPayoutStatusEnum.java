package com.yeshimin.yeahboot.data.common.enums;

import com.yeshimin.yeahboot.common.common.enums.base.IValueEnum;
import lombok.Getter;

/**
 * 店铺分销打款批次状态
 */
@Getter
public enum DistributionPayoutStatusEnum implements IValueEnum {

    PENDING("1", "待打款"),
    PAID("2", "已打款"),
    CANCELED("3", "已取消");

    private final String value;
    private final String desc;

    DistributionPayoutStatusEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    public static DistributionPayoutStatusEnum of(String value) {
        for (DistributionPayoutStatusEnum e : DistributionPayoutStatusEnum.values()) {
            if (e.getValue().equals(value)) {
                return e;
            }
        }
        return null;
    }
}
