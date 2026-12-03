package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.data.domain.base.ShopConditionBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_order")
public class OrderEntity extends ShopConditionBaseEntity<OrderEntity> {

    /**
     * 会员ID
     */
    private Long memberId;

    /**
     * 会员昵称（快照）
     */
    private String memberNickname;

    /**
     * 会员头像（快照）
     */
    private String memberAvatar;

    /**
     * 订单编号
     */
    private String orderNo;

    /**
     * 买家订单备注
     */
    private String buyerRemark;

    /**
     * 订单类型：见订单类型枚举
     */
    private Integer orderType;

    /**
     * 总金额
     */
    private BigDecimal totalAmount;

    /**
     * 优惠金额
     */
    private BigDecimal discountAmount;

    /**
     * 运费金额
     */
    private BigDecimal freightAmount;

    /**
     * 最终金额
     */
    private BigDecimal finalAmount;

    /**
     * 支付网关实际扣款金额
     */
    private BigDecimal payAmount;

    /**
     * App构建目标快照
     */
    private String appTarget;

    /**
     * 订单支付方式：JSAPI/WX_H5/MOCK
     */
    private String paymentMethod;

    /**
     * 微信交易类型快照
     */
    private String paymentTradeType;

    /**
     * 支付收款模式：1平台普通商户直收，2服务商代子商户收款，3独立店铺普通商户直收
     */
    private String collectionMode;

    /**
     * 订单结算模式：1平台线下结算，2微信分账，3无需二次结算
     */
    private String settlementMode;

    /**
     * 支付通道ID
     */
    private Long paymentChannelId;

    /**
     * 支付通道编码
     */
    private String paymentChannelCode;

    /**
     * 支付应用AppID快照
     */
    private String paymentAppId;

    /**
     * 收款商户号快照
     */
    private String paymentMchId;

    /**
     * 子商户号快照
     */
    private String paymentSubMchId;

    /**
     * 下单时的平台佣金比例快照
     */
    private BigDecimal settlementCommissionRate;

    /**
     * 下单时的延迟结算天数快照
     */
    private Integer settlementDelayDays;

    /**
     * 状态：1-待付款 2-待发货 3-待收货 4-交易成功 5-交易关闭 6-退款 7-售后
     */
    private String status;

    /**
     * 退款状态：0-无 1-申请中 2-处理中 3-退款成功 4-已拒绝 5-退款失败
     */
    private String refundStatus;

    /**
     * 售后状态：0-无 1-申请中 2-处理中 3-售后完成 4-已驳回
     */
    private String afterSaleStatus;

    /**
     * 是否已评价
     */
    private Boolean isReviewed;

    /**
     * 微信预支付ID
     */
    private String wxPrepayId;

    /**
     * 微信H5支付链接
     */
    private String wxH5Url;

    /**
     * 微信支付订单号
     */
    private String wxTransactionId;

    /**
     * 支付成功时间
     */
    private LocalDateTime paySuccessTime;

    /**
     * 支付超时时间
     */
    private LocalDateTime payExpireTime;

    /**
     * 订单关闭时间
     */
    private LocalDateTime closeTime;

    /**
     * 订单关闭原因
     */
    private String closeReason;

    /**
     * 退款申请时间
     */
    private LocalDateTime refundApplyTime;

    /**
     * 退款申请原因
     */
    private String refundApplyReason;

    /**
     * 退款申请补充说明
     */
    private String refundApplyDescription;

    /**
     * 退款确认时间
     */
    private LocalDateTime refundConfirmTime;

    /**
     * 退款确认备注
     */
    private String refundConfirmRemark;

    /**
     * 退款拒绝时间
     */
    private LocalDateTime refundRejectTime;

    /**
     * 退款拒绝原因
     */
    private String refundRejectReason;

    /**
     * 第三方退款成功时间
     */
    private LocalDateTime refundSuccessTime;

    /**
     * 第三方退款摘要备注
     */
    private String refundSummary;

    /**
     * 售后类型：1-仅退款 2-退货退款
     */
    private Integer refundType;

    /**
     * 退货物流公司编码
     */
    private String returnDeliveryProviderCode;

    /**
     * 退货物流公司名称
     */
    private String returnDeliveryProviderName;

    /**
     * 退货物流单号
     */
    private String returnTrackingNo;

    /**
     * 买家退货发货时间
     */
    private LocalDateTime returnShipTime;

    /**
     * 商家确认收货时间
     */
    private LocalDateTime returnReceiveTime;

    // 收货方地址相关 <<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<

    /**
     * 收货方姓名
     */
    private String receiverName;

    /**
     * 收货方联系方式（手机号或电话号）
     */
    private String receiverContact;

    /**
     * 收货方省份编码
     */
    private String receiverProvinceCode;

    /**
     * 收货方省份名称
     */
    private String receiverProvinceName;

    /**
     * 收货方城市编码
     */
    private String receiverCityCode;

    /**
     * 收货方城市名称
     */
    private String receiverCityName;

    /**
     * 收货方区县编码
     */
    private String receiverDistrictCode;

    /**
     * 收货方区县名称
     */
    private String receiverDistrictName;

    /**
     * 收货方详细地址
     */
    private String receiverDetailAddress;

    /**
     * 收货方完整地址（冗余：省市区+详细地址）
     */
    private String receiverFullAddress;

    /**
     * 收货方邮政编码
     */
    private String receiverPostalCode;

    // 收货方收货地址相关 >>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>

    // 发货方发货地址相关 <<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<<

    /**
     * 发货方姓名
     */
    private String shipperName;

    /**
     * 发货方联系方式（手机号或电话号）
     */
    private String shipperContact;

    /**
     * 发货方省份编码
     */
    private String shipperProvinceCode;

    /**
     * 发货方省份名称
     */
    private String shipperProvinceName;

    /**
     * 发货方城市编码
     */
    private String shipperCityCode;

    /**
     * 发货方城市名称
     */
    private String shipperCityName;

    /**
     * 发货方区县编码
     */
    private String shipperDistrictCode;

    /**
     * 发货方区县名称
     */
    private String shipperDistrictName;

    /**
     * 发货方详细地址
     */
    private String shipperDetailAddress;

    /**
     * 发货方完整地址（冗余：省市区+详细地址）
     */
    private String shipperFullAddress;

    /**
     * 发货方邮政编码
     */
    private String shipperPostalCode;

    // 发货方发货地址相关 >>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>>

    /**
     * 快递公司编码
     */
    private String deliveryProviderCode;

    /**
     * 快递公司名称（快照）
     */
    private String deliveryProviderName;

    /**
     * 快递单号
     */
    private String trackingNo;

    /**
     * 发货时间（手动发货时该时间不一定准确）
     */
    private LocalDateTime shipTime;

    /**
     * 签收超时时间
     */
    private LocalDateTime receiveExpireTime;

    /**
     * 签收时间
     */
    private LocalDateTime receiveTime;

    /**
     * 签收备注
     */
    private String receiveRemark;

    @TableField(exist = false)
    private String shopName;

    @TableField(exist = false)
    private String merchantName;
}
