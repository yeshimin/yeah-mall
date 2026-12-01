package com.yeshimin.yeahboot.data.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 平台分销总览（只读）
 */
@Data
public class AdminDistributionOverviewVo {

    private BigDecimal totalCommission = BigDecimal.ZERO;

    private BigDecimal pendingCommission = BigDecimal.ZERO;

    private BigDecimal availableCommission = BigDecimal.ZERO;

    private BigDecimal settledCommission = BigDecimal.ZERO;

    private Long merchantCount = 0L;

    private Long promoterCount = 0L;

    private Long inviteeCount = 0L;

    private Long orderCount = 0L;

    private BigDecimal orderAmount = BigDecimal.ZERO;

    private List<DistributionMerchantRankVo> merchantRanks = new ArrayList<>();
}
