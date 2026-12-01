package com.yeshimin.yeahboot.data.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 店铺分销统计
 */
@Data
public class DistributionStatsVo {

    /**
     * 已通过推广员数
     */
    private Long promoterCount = 0L;

    /**
     * 待审核推广员数
     */
    private Long pendingPromoterCount = 0L;

    /**
     * 邀请人数
     */
    private Long inviteeCount = 0L;

    /**
     * 分销订单数
     */
    private Long orderCount = 0L;

    /**
     * 分销订单金额
     */
    private BigDecimal orderAmount = BigDecimal.ZERO;

    /**
     * 待结算佣金
     */
    private BigDecimal pendingCommission = BigDecimal.ZERO;

    /**
     * 可打款佣金
     */
    private BigDecimal availableCommission = BigDecimal.ZERO;

    /**
     * 已打款佣金
     */
    private BigDecimal settledCommission = BigDecimal.ZERO;

    /**
     * 已取消佣金
     */
    private BigDecimal canceledCommission = BigDecimal.ZERO;
}
