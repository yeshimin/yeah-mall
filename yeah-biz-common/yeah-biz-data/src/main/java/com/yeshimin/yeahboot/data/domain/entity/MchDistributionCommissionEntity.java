package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.data.domain.base.ShopConditionBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 店铺分销佣金台账
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_mch_distribution_commission")
public class MchDistributionCommissionEntity extends ShopConditionBaseEntity<MchDistributionCommissionEntity> {

    /**
     * 订单ID
     */
    private Long orderId;

    /**
     * 订单明细ID
     */
    private Long orderItemId;

    /**
     * 订单编号
     */
    private String orderNo;

    /**
     * 商品SPU ID（秒杀/拼团为原始商品SPU）
     */
    private Long spuId;

    /**
     * SKU ID（订单明细中的SKU）
     */
    private Long skuId;

    /**
     * 推广员会员ID
     */
    private Long promoterMemberId;

    /**
     * 被邀请人会员ID
     */
    private Long inviteeMemberId;

    /**
     * 分销层级：1 一级，2 二级
     */
    private Integer level;

    /**
     * 佣金类型：1 正常佣金，2 退款追回
     */
    private Integer commissionType;

    /**
     * 佣金计算基数
     */
    private BigDecimal baseAmount;

    /**
     * 佣金比例，单位百分比
     */
    private BigDecimal rate;

    /**
     * 佣金金额，追回为负数
     */
    private BigDecimal amount;

    /**
     * 状态：1待订单完成，2待结算，3打款中，4已打款，5已取消
     */
    private String status;

    /**
     * 可结算时间
     */
    private LocalDateTime availableTime;

    /**
     * 打款批次ID
     */
    private Long payoutId;

    /**
     * 打款时间
     */
    private LocalDateTime settledTime;

    /**
     * 订单完成后的冻结天数快照
     */
    private Integer freezeDays;

    /**
     * 备注
     */
    private String remark;

    /**
     * 推广员昵称（查询展示用）
     */
    @TableField(exist = false)
    private String promoterNickname;

    @TableField(exist = false)
    private String shopName;

    /**
     * 被邀请人昵称（查询展示用）
     */
    @TableField(exist = false)
    private String inviteeNickname;

    /**
     * 商品名称快照
     */
    private String spuName;

    /**
     * SKU名称快照
     */
    private String skuName;

    /**
     * 商品主图快照
     */
    private String spuMainImage;
}
