package com.yeshimin.yeahboot.merchant.domain.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 推广员启停
 */
@Data
public class MchDistributionPromoterStatusDto {

    @NotNull(message = "店铺ID不能为空")
    private Long shopId;

    @NotNull(message = "推广员ID不能为空")
    private Long id;

    @NotNull(message = "启停状态不能为空")
    private Boolean enabled;
}
