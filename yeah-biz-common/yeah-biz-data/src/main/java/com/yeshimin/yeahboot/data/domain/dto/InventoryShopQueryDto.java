package com.yeshimin.yeahboot.data.domain.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;

/**
 * 平台店铺库存汇总查询参数。
 */
@Data
public class InventoryShopQueryDto {

    private String keyword;

    /**
     * normal/warning/danger
     */
    private String state;

    @Min(value = 1, message = "页码不能小于1")
    private Integer page = 1;

    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 500, message = "每页最多500条")
    private Integer limit = 20;
}
