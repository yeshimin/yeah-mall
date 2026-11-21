package com.yeshimin.yeahboot.merchant.domain.dto;

import com.yeshimin.yeahboot.common.common.config.mybatis.QueryField;
import com.yeshimin.yeahboot.merchant.domain.base.ShopDataBaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商家查询商品规格定义 DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ProductSpecDefQueryDto extends ShopDataBaseDomain {

    /**
     * 规格名称
     */
    @QueryField(type = QueryField.Type.LIKE)
    private String specName;
}