package com.yeshimin.yeahboot.data.domain.dto;

import lombok.Data;

import java.math.BigDecimal;

/**
 * App商品搜索查询条件
 */
@Data
public class ProductSpuSearchQuery {

    private String keyword;

    private Long categoryId;

    private BigDecimal minPrice;

    private BigDecimal maxPrice;

    private String sortBy;
}
