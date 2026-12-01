package com.yeshimin.yeahboot.service;

import com.yeshimin.yeahboot.data.domain.entity.ProductSkuEntity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MemberPriceServiceTest {

    private final MemberPriceService service = new MemberPriceService();

    @Test
    void guestUsesRegularPrice() {
        ProductSkuEntity sku = sku("99.00", "88.00");
        assertEquals(new BigDecimal("99.00"), service.resolve(null, sku));
    }

    @Test
    void memberUsesMemberPriceWhenConfigured() {
        ProductSkuEntity sku = sku("99.00", "88.00");
        assertEquals(new BigDecimal("88.00"), service.resolve(1L, sku));
    }

    @Test
    void memberFallsBackToRegularPriceWhenMemberPriceMissing() {
        ProductSkuEntity sku = sku("99.00", null);
        assertEquals(new BigDecimal("99.00"), service.resolve(1L, sku));
    }

    private ProductSkuEntity sku(String price, String memberPrice) {
        ProductSkuEntity sku = new ProductSkuEntity();
        sku.setPrice(new BigDecimal(price));
        sku.setMemberPrice(memberPrice == null ? null : new BigDecimal(memberPrice));
        return sku;
    }
}
