package com.yeshimin.yeahboot.data.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * App 推广中心概览
 */
@Data
public class DistributionCenterVo {

    /**
     * 店铺是否开启分销
     */
    private Boolean enabled;

    /**
     * 分销层级
     */
    private Integer levelCount;

    /**
     * 商品范围：1全部商品，2指定商品
     */
    private Integer productScope;

    /**
     * 当前会员推广员状态：为空表示未申请
     */
    private String promoterStatus;

    /**
     * 邀请码，仅已通过推广员返回
     */
    private String inviteCode;

    /**
     * 一级邀请人数
     */
    private Long level1Count = 0L;

    /**
     * 二级邀请人数
     */
    private Long level2Count = 0L;

    /**
     * 累计佣金
     */
    private BigDecimal totalCommission = BigDecimal.ZERO;

    /**
     * 预计佣金：订单尚未完成
     */
    private BigDecimal expectedCommission = BigDecimal.ZERO;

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
}
