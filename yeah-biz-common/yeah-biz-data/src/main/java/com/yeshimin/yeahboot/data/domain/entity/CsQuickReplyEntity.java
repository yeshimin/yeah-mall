package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.data.domain.base.ShopConditionBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商家客服快捷回复表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_cs_quick_reply")
public class CsQuickReplyEntity extends ShopConditionBaseEntity<CsQuickReplyEntity> {

    private String content;

    private Integer sort;

    /**
     * 状态：1启用，0停用
     */
    private Integer status;
}
