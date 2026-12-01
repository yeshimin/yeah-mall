package com.yeshimin.yeahboot.data.common.enums;

import com.yeshimin.yeahboot.common.common.enums.base.IValueEnum;
import lombok.Getter;

/**
 * 店铺分销商品范围
 */
@Getter
public enum DistributionProductScopeEnum implements IValueEnum {

    ALL("1", "全部商品"),
    SELECTED("2", "指定商品");

    private final String value;
    private final String desc;

    DistributionProductScopeEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    public static DistributionProductScopeEnum of(Integer value) {
        if (value == null) {
            return null;
        }
        for (DistributionProductScopeEnum e : DistributionProductScopeEnum.values()) {
            if (e.getValue().equals(String.valueOf(value))) {
                return e;
            }
        }
        return null;
    }
}
