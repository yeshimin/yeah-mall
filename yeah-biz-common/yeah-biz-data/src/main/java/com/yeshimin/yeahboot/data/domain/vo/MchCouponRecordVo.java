package com.yeshimin.yeahboot.data.domain.vo;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商家优惠券领取和使用记录视图
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MchCouponRecordVo extends BaseDomain {

    /**
     * 会员优惠券ID
     */
    private Long id;

    /**
     * 商家优惠券ID
     */
    private Long couponId;

    /**
     * 优惠券名称
     */
    private String couponName;

    /**
     * 优惠券类型
     */
    private Integer couponType;

    /**
     * 优惠券金额或折扣
     */
    private BigDecimal couponValue;

    /**
     * 最低使用金额
     */
    private BigDecimal minAmount;

    /**
     * 会员名称
     */
    private String memberName;

    /**
     * 会员账号
     */
    private String memberAccount;

    /**
     * 会员手机号
     */
    private String memberMobile;

    /**
     * 使用范围：1-店铺通用 2-指定商品 3-指定分类
     */
    private Integer useRange;

    /**
     * 使用范围目标名称
     */
    private String targetName;

    /**
     * 有效期起始时间
     */
    private LocalDateTime beginTime;

    /**
     * 有效期截止时间
     */
    private LocalDateTime endTime;

    /**
     * 使用订单编号
     */
    private String orderNo;

    /**
     * 订单金额
     */
    private BigDecimal orderAmount;

    /**
     * 优惠金额
     */
    private BigDecimal discountAmount;

    /**
     * 使用时间
     */
    private LocalDateTime useTime;

    /**
     * 优惠券状态
     */
    private Integer status;

    /**
     * 领取渠道：1普通领取，2积分兑换
     */
    private Integer receiveChannel;

    /**
     * 领取渠道名称
     */
    private String receiveChannelName;

    /**
     * 来源积分订单编号
     */
    private String sourcePointsOrderNo;
}
