package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.data.domain.base.ShopConditionBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 店铺分销漏斗事件
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_mch_distribution_event")
public class MchDistributionEventEntity extends ShopConditionBaseEntity<MchDistributionEventEntity> {

    /**
     * 推广员会员ID
     */
    private Long promoterMemberId;

    /**
     * 被邀请人会员ID
     */
    private Long inviteeMemberId;

    /**
     * 事件类型：visit/register/login/order/complete/refund
     */
    private String eventType;

    /**
     * 订单ID
     */
    private Long orderId;

    /**
     * 订单编号
     */
    private String orderNo;

    /**
     * 订单金额
     */
    private BigDecimal amount;

    /**
     * 事件时间
     */
    private LocalDateTime eventTime;
}
