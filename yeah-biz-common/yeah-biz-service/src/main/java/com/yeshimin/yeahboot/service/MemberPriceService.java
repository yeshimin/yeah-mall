package com.yeshimin.yeahboot.service;

import com.yeshimin.yeahboot.data.domain.entity.ProductSkuEntity;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class MemberPriceService {

    public BigDecimal resolve(Long memberId, ProductSkuEntity sku) {
        if (memberId != null && sku.getMemberPrice() != null) {
            return sku.getMemberPrice();
        }
        return sku.getPrice();
    }
}
