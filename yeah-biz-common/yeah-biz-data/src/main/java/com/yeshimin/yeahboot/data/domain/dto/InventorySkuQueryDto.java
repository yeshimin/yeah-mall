package com.yeshimin.yeahboot.data.domain.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

/**
 * 库存SKU查询参数。
 */
@Data
public class InventorySkuQueryDto {

    @NotNull(message = "店铺ID不能为空")
    private Long shopId;

    private String keyword;

    private String specCode;

    /**
     * normal/warning/out
     */
    private String state;

    @Min(value = 1, message = "页码不能小于1")
    private Integer page = 1;

    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 500, message = "每页最多500条")
    private Integer limit = 20;
}
