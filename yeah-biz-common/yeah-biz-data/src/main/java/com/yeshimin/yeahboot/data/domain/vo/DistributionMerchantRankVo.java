package com.yeshimin.yeahboot.data.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 平台分销商家排行（只读）
 */
@Data
public class DistributionMerchantRankVo {

    private Long shopId;

    private String shopName;

    private BigDecimal commissionAmount = BigDecimal.ZERO;

    private BigDecimal orderAmount = BigDecimal.ZERO;

    private Long promoterCount = 0L;

    private Long orderCount = 0L;
}
