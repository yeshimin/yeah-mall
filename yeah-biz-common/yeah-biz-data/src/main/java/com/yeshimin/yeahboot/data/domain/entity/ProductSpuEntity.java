package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.common.controller.validation.Create;
import com.yeshimin.yeahboot.data.domain.base.ShopConditionBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 商品SPU表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_product_spu")
public class ProductSpuEntity extends ShopConditionBaseEntity<ProductSpuEntity> {

    /**
     * 商品分类ID
     */
    @NotNull(message = "商品分类ID不能为空", groups = {Create.class})
    private Long categoryId;

    /**
     * 商品名称
     */
    @NotBlank(message = "商品名称不能为空", groups = {Create.class})
    private String name;

    /**
     * 商品副标题
     */
    private String subtitle;

    /**
     * 销量
     */
    private Long sales;

    /**
     * sku最低价
     */
    private BigDecimal minPrice;

    /**
     * sku最高价
     */
    private BigDecimal maxPrice;

    /**
     * 主图
     */
    private String mainImage;

    /**
     * 商品视频文件key
     */
    private String videoFileKey;

    /**
     * 商品视频封面文件key
     */
    private String videoCoverFileKey;

    /**
     * 运费模板ID；为空时继承店铺默认模板
     */
    private Long freightTemplateId;

    /**
     * 详细描述
     */
    private String detailDesc;

    /**
     * 是否上架
     */
    private Boolean isEnabled;
}
