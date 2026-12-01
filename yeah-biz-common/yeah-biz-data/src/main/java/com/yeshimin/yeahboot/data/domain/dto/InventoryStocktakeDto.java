package com.yeshimin.yeahboot.data.domain.dto;

import lombok.Data;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 库存盘点参数。actualPhysical为仓库实盘账面数量。
 */
@Data
public class InventoryStocktakeDto {

    @NotNull(message = "店铺ID不能为空")
    private Long shopId;

    @NotNull(message = "SKU ID不能为空")
    private Long skuId;

    @NotNull(message = "实盘数量不能为空")
    @Min(value = 0, message = "实盘数量不能小于0")
    private Integer actualPhysical;

    @NotBlank(message = "盘点原因不能为空")
    @Size(max = 500, message = "盘点原因不能超过500个字符")
    private String remark;

    @NotBlank(message = "幂等键不能为空")
    @Size(max = 128, message = "幂等键不能超过128个字符")
    private String idempotentKey;
}
