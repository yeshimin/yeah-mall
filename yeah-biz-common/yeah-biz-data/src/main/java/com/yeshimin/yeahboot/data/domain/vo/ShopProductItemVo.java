package com.yeshimin.yeahboot.data.domain.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class ShopProductItemVo extends BaseDomain {

    /**
     * ID
     * 预览场景是skuId，订单列表场景是订单明细ID
     */
    private Long id;

    /**
     * 店铺ID
     */
    @JsonIgnore
    private Long shopId;

    /**
     * 店铺名称
     */
    @JsonIgnore
    private String shopName;

    /**
     * spu ID
     */
    private Long spuId;

    /**
     * spu名称
     */
    private String spuName;

    /**
     * spu主图
     */
    private String spuMainImage;

    /**
     * sku ID
     */
    private Long skuId;

    /**
     * sku名称
     */
    private String skuName;

    /**
     * 规格
     */
    private List<ProductSpecOptVo> specs;

    /**
     * 价格（单价）
     */
    private BigDecimal price;

    /**
     * 数量
     */
    private Integer quantity;

    /**
     * 可售库存
     */
    private Integer stock;
}
