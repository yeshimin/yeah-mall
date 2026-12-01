package com.yeshimin.yeahboot.data.common.enums;

import com.yeshimin.yeahboot.common.common.enums.base.IValueEnum;
import lombok.Getter;

/**
 * 店铺分销推广员状态
 */
@Getter
public enum DistributionPromoterStatusEnum implements IValueEnum {

    PENDING("1", "待审核"),
    APPROVED("2", "已通过"),
    REJECTED("3", "已拒绝"),
    DISABLED("4", "已停用");

    private final String value;
    private final String desc;

    DistributionPromoterStatusEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    public static DistributionPromoterStatusEnum of(String value) {
        for (DistributionPromoterStatusEnum e : DistributionPromoterStatusEnum.values()) {
            if (e.getValue().equals(value)) {
                return e;
            }
        }
        return null;
    }
}
