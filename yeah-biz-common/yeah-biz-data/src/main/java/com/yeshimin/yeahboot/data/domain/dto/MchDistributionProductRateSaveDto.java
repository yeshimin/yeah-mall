package com.yeshimin.yeahboot.data.domain.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 商品分销费率保存
 */
@Data
public class MchDistributionProductRateSaveDto {

    @NotNull(message = "店铺ID不能为空")
    private Long shopId;

    @NotNull(message = "商品SPU ID不能为空")
    private Long spuId;

    private BigDecimal level1Rate;

    private BigDecimal level2Rate;

    @NotNull(message = "是否参与分销不能为空")
    private Boolean isEnabled;
}
