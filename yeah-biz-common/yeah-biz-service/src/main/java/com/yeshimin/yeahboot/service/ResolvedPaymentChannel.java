package com.yeshimin.yeahboot.service;

import cn.hutool.core.util.StrUtil;
import com.yeshimin.yeahboot.data.common.enums.PaymentCollectionModeEnum;
import com.yeshimin.yeahboot.data.domain.entity.PaymentChannelEntity;
import lombok.Getter;

/**
 * 已解析的支付路由与凭据
 */
@Getter
public class ResolvedPaymentChannel {

    /**
     * 订单实际选择的支付路由
     */
    private final PaymentChannelEntity route;

    /**
     * 发起请求和验签使用的主通道凭据
     */
    private final PaymentChannelEntity credential;

    public ResolvedPaymentChannel(PaymentChannelEntity route, PaymentChannelEntity credential) {
        this.route = route;
        this.credential = credential;
    }

    /**
     * 获取订单保存的路由ID
     */
    public Long getRouteId() {
        return route.getId();
    }

    /**
     * 获取回调使用的通道编码
     */
    public String getChannelCode() {
        return route.getChannelCode();
    }

    /**
     * 获取支付收款模式
     */
    public String getCollectionMode() {
        return route.getCollectionMode();
    }

    /**
     * 获取路由配置的H5支付AppID
     */
    public String getH5AppId() {
        return StrUtil.blankToDefault(route.getH5AppId(), credential.getH5AppId());
    }

    /**
     * 获取当前付款人OpenID所属的AppID
     */
    public String getAppId() {
        if (this.usesSubApp()) {
            return route.getSubAppId();
        }
        return StrUtil.blankToDefault(route.getAppId(), credential.getAppId());
    }

    /**
     * 获取当前付款人AppID对应的AppSecret
     */
    public String getAppSecret() {
        if (this.usesSubApp()) {
            return route.getSubAppSecret();
        }
        return StrUtil.blankToDefault(route.getAppSecret(), credential.getAppSecret());
    }

    /**
     * 获取发起微信支付请求的商户号
     */
    public String getMchId() {
        return StrUtil.blankToDefault(route.getMchId(), credential.getMchId());
    }

    /**
     * 获取服务商模式子商户号
     */
    public String getSubMchId() {
        return route.getSubMchId();
    }

    /**
     * 获取支付回调地址
     */
    public String getPayNotifyUrl() {
        return StrUtil.blankToDefault(route.getPayNotifyUrl(), credential.getPayNotifyUrl());
    }

    /**
     * 获取退款回调地址
     */
    public String getRefundNotifyUrl() {
        return StrUtil.blankToDefault(route.getRefundNotifyUrl(), credential.getRefundNotifyUrl());
    }

    /**
     * 判断服务商路由是否使用子商户AppID
     */
    private boolean usesSubApp() {
        return PaymentCollectionModeEnum.PLATFORM_PARTNER.getValue().equals(this.getCollectionMode())
                && StrUtil.isNotBlank(route.getSubAppId());
    }
}