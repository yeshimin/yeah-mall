package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.data.domain.base.ShopConditionBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 店铺运费模板
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_freight_template")
public class FreightTemplateEntity extends ShopConditionBaseEntity<FreightTemplateEntity> {

    /**
     * 模板名称
     */
    private String name;

    /**
     * 默认运费
     */
    private BigDecimal defaultFee;

    /**
     * 满额免邮门槛，0 表示不设门槛
     */
    private BigDecimal freeThreshold;

    /**
     * 是否店铺默认模板
     */
    private Boolean isDefault;

    /**
     * 是否启用
     */
    private Boolean isEnabled;
}