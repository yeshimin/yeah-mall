package com.yeshimin.yeahboot.data.domain.dto;

import lombok.Data;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

/**
 * 保存店铺库存预警阈值。
 */
@Data
public class InventoryWarningThresholdDto {

    @NotNull(message = "店铺ID不能为空")
    private Long shopId;

    @NotNull(message = "预警阈值不能为空")
    @Min(value = 0, message = "预警阈值不能小于0")
    private Integer warningThreshold;
}
