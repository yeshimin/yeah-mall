package com.yeshimin.yeahboot.data.domain.vo;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 商家结算台账统计
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SettlementStatsVo extends BaseDomain {

    /**
     * 待结算净额
     */
    private BigDecimal pendingAmount = BigDecimal.ZERO;

    /**
     * 待结算记录数
     */
    private Integer pendingCount = 0;

    /**
     * 已到可结算时间的待结算净额
     */
    private BigDecimal availableAmount = BigDecimal.ZERO;

    /**
     * 已到可结算时间的待结算记录数
     */
    private Integer availableCount = 0;

    /**
     * 累计已结算金额
     */
    private BigDecimal settledAmount = BigDecimal.ZERO;

    /**
     * 已结算记录数
     */
    private Integer settledCount = 0;

    /**
     * 已取消记录数
     */
    private Integer canceledCount = 0;
}