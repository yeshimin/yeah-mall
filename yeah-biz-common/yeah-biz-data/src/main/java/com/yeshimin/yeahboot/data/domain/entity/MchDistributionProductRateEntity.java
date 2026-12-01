package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.data.domain.base.ShopConditionBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 店铺分销商品费率覆盖
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_mch_distribution_product_rate")
public class MchDistributionProductRateEntity extends ShopConditionBaseEntity<MchDistributionProductRateEntity> {

    /**
     * 商品SPU ID
     */
    private Long spuId;

    /**
     * 一级佣金比例，为空表示继承店铺默认
     */
    private BigDecimal level1Rate;

    /**
     * 二级佣金比例，为空表示继承店铺默认
     */
    private BigDecimal level2Rate;

    /**
     * 是否参与分销
     */
    private Boolean isEnabled;

    /**
     * 商品名称（查询展示用）
     */
    @TableField(exist = false)
    private String spuName;

    /**
     * 商品主图（查询展示用）
     */
    @TableField(exist = false)
    private String spuMainImage;
}
