package com.yeshimin.yeahboot.merchant.domain.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 推广员审核
 */
@Data
public class MchDistributionPromoterAuditDto {

    @NotNull(message = "店铺ID不能为空")
    private Long shopId;

    @NotNull(message = "推广员ID不能为空")
    private Long id;

    @NotNull(message = "审核结果不能为空")
    private Boolean approved;

    private String remark;
}
