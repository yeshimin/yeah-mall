package com.yeshimin.yeahboot.data.domain.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;

/**
 * 库存流水查询参数。shopId为空表示平台查询。
 */
@Data
public class InventoryLedgerQueryDto {

    private Long shopId;

    private Long skuId;

    private String keyword;

    private String type;

    private String bizNo;

    /**
     * 仅平台异常流水：MANUAL_ADJUST/STOCKTAKE/SKU_EDIT
     */
    private Boolean abnormal;

    @Min(value = 1, message = "页码不能小于1")
    private Integer page = 1;

    @Min(value = 1, message = "每页数量不能小于1")
    @Max(value = 500, message = "每页最多500条")
    private Integer limit = 20;
}
