package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.data.domain.base.ShopConditionBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商家优惠券表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_mch_coupon")
public class MchCouponEntity extends ShopConditionBaseEntity<MchCouponEntity> {

    /**
     * 优惠券名称
     */
    private String name;

    /**
     * 优惠券描述
     */
    private String description;

    /**
     * 优惠券类型：1-满减券 2-折扣券 3-无门槛券
     */
    private Integer type;

    /**
     * 优惠金额
     */
    private BigDecimal amount;

    /**
     * 优惠折扣（计算要乘以100%）
     */
    private BigDecimal discount;

    /**
     * 使用门槛金额
     */
    private BigDecimal minAmount;

    /**
     * 总数量
     */
    private Integer quantity;

    /**
     * 已领取数量
     */
    private Integer received;

    /**
     * 已占用或使用数量
     */
    private Integer used;

    /**
     * 每人限领数量
     */
    private Integer perLimit;

    /**
     * 使用范围：1-店铺通用 2-指定商品 3-指定分类
     */
    private Integer useRange;

    /**
     * 目标ID（取决于使用范围）
     */
    private Long targetId;

    /**
     * 是否支持拼团订单使用
     */
    private Boolean isSupportGroupBuy;

    /**
     * 是否允许作为积分商品兑换
     */
    private Boolean isPointsExchangeEnabled;

    /**
     * 是否生日券
     */
    private Boolean isBirthdayCoupon;

    /**
     * 生日券领取后有效天数
     */
    private Integer birthdayValidDays;

    /**
     * 有效期起始时间
     */
    private LocalDateTime beginTime;

    /**
     * 有效期截止时间
     */
    private LocalDateTime endTime;

    /**
     * 是否启用
     */
    private Boolean isEnabled;

    /**
     * 备注
     */
    private String remark;
}
