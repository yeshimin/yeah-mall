package com.yeshimin.yeahboot.merchant.domain.vo;

import com.yeshimin.yeahboot.data.domain.entity.ProductSpecDefEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商品规格定义VO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ProductSpecDefVo extends ProductSpecDefEntity {

    /**
     * 规格选项数量
     */
    private Integer optCount;
}