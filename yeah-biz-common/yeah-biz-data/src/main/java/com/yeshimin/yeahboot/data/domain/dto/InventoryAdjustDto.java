package com.yeshimin.yeahboot.data.domain.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Positive;
import javax.validation.constraints.Size;

/**
 * 人工入库/出库参数。
 */
@Data
public class InventoryAdjustDto {

    @NotNull(message = "店铺ID不能为空")
    private Long shopId;

    @NotNull(message = "SKU ID不能为空")
    private Long skuId;

    /**
     * PURCHASE_IN/OTHER_IN/DAMAGE_OUT/OTHER_OUT
     */
    @NotBlank(message = "调整类型不能为空")
    private String type;

    @NotNull(message = "调整数量不能为空")
    @Positive(message = "调整数量必须大于0")
    private Integer quantity;

    @NotBlank(message = "调整原因不能为空")
    @Size(max = 500, message = "调整原因不能超过500个字符")
    private String remark;

    @NotBlank(message = "幂等键不能为空")
    @Size(max = 128, message = "幂等键不能超过128个字符")
    private String idempotentKey;
}
