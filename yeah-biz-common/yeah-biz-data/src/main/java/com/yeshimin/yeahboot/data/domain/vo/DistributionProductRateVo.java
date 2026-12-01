package com.yeshimin.yeahboot.data.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 商家商品费率视图
 */
@Data
public class DistributionProductRateVo {

    /**
     * 商品SPU ID
     */
    private Long spuId;

    /**
     * 商品名称
     */
    private String spuName;

    /**
     * 商品主图
     */
    private String spuMainImage;

    /**
     * 一级佣金比例，空表示继承
     */
    private BigDecimal level1Rate;

    /**
     * 二级佣金比例，空表示继承
     */
    private BigDecimal level2Rate;

    /**
     * 是否参与分销
     */
    private Boolean isEnabled;

    /**
     * 是否存在商品级覆盖
     */
    private Boolean hasOverride;

    /**
     * 店铺默认一级费率
     */
    private BigDecimal defaultLevel1Rate;

    /**
     * 店铺默认二级费率
     */
    private BigDecimal defaultLevel2Rate;
}
