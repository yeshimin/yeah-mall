package com.yeshimin.yeahboot.merchant.domain.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 确认分销打款
 */
@Data
public class MchDistributionPayoutConfirmDto {

    @NotNull(message = "店铺ID不能为空")
    private Long shopId;

    @NotNull(message = "打款批次ID不能为空")
    private Long id;

    private String transactionNo;

    private String proof;

    private String remark;
}
