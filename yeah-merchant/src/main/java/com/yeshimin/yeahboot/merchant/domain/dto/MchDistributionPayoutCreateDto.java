package com.yeshimin.yeahboot.merchant.domain.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 创建分销打款批次
 */
@Data
public class MchDistributionPayoutCreateDto {

    @NotNull(message = "店铺ID不能为空")
    private Long shopId;

    @NotNull(message = "推广员会员ID不能为空")
    private Long promoterMemberId;

    /**
     * 指定佣金ID，为空时汇总该推广员全部可打款佣金
     */
    private List<Long> commissionIds;

    private String remark;
}
