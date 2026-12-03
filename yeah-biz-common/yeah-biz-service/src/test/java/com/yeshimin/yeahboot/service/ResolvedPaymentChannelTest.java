package com.yeshimin.yeahboot.service;

import com.yeshimin.yeahboot.data.common.enums.PaymentCollectionModeEnum;
import com.yeshimin.yeahboot.data.domain.entity.PaymentChannelEntity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ResolvedPaymentChannelTest {

    @Test
    void inheritsMerchantCredentialsAndUsesShopAppOverride() {
        PaymentChannelEntity parent = new PaymentChannelEntity();
        parent.setId(1L);
        parent.setChannelCode("merchant");
        parent.setCollectionMode(PaymentCollectionModeEnum.SHOP_DIRECT.getValue());
        parent.setAppId("platform-app");
        parent.setAppSecret("platform-secret");
        parent.setMchId("mch-1");
        parent.setPayNotifyUrl("https://pay");
        parent.setRefundNotifyUrl("https://refund");

        PaymentChannelEntity route = new PaymentChannelEntity();
        route.setId(2L);
        route.setChannelCode("shop");
        route.setParentId(parent.getId());
        route.setCollectionMode(PaymentCollectionModeEnum.SHOP_DIRECT.getValue());
        route.setAppId("shop-app");
        route.setAppSecret("shop-secret");

        ResolvedPaymentChannel channel = new ResolvedPaymentChannel(route, parent);
        assertEquals("shop-app", channel.getAppId());
        assertEquals("shop-secret", channel.getAppSecret());
        assertEquals("mch-1", channel.getMchId());
        assertEquals("https://pay", channel.getPayNotifyUrl());
        assertEquals("https://refund", channel.getRefundNotifyUrl());
        assertEquals("shop", channel.getChannelCode());
    }

    @Test
    void usesSubAppForPartnerShopRoute() {
        PaymentChannelEntity parent = new PaymentChannelEntity();
        parent.setId(1L);
        parent.setCollectionMode(PaymentCollectionModeEnum.PLATFORM_PARTNER.getValue());
        parent.setAppId("sp-app");
        parent.setMchId("sp-mch");

        PaymentChannelEntity route = new PaymentChannelEntity();
        route.setId(2L);
        route.setParentId(parent.getId());
        route.setCollectionMode(PaymentCollectionModeEnum.PLATFORM_PARTNER.getValue());
        route.setSubAppId("sub-app");
        route.setSubAppSecret("sub-secret");
        route.setSubMchId("sub-mch");

        ResolvedPaymentChannel channel = new ResolvedPaymentChannel(route, parent);
        assertEquals("sub-app", channel.getAppId());
        assertEquals("sub-secret", channel.getAppSecret());
        assertEquals("sp-mch", channel.getMchId());
        assertEquals("sub-mch", channel.getSubMchId());
    }
}