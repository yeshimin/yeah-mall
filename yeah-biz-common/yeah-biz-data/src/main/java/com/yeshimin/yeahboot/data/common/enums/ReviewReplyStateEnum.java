package com.yeshimin.yeahboot.data.common.enums;

import com.yeshimin.yeahboot.common.common.enums.base.IValueEnum;
import lombok.Getter;

/**
 * 评价回复状态筛选类型
 */
@Getter
public enum ReviewReplyStateEnum implements IValueEnum {

    PENDING("pending", "待商家回复"),
    DONE("done", "待买家回复");

    /**
     * 类型值
     */
    private final String value;

    /**
     * 类型描述
     */
    private final String desc;

    /**
     * 创建评价回复状态筛选类型枚举
     */
    ReviewReplyStateEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }
}