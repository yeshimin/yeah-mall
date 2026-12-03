package com.yeshimin.yeahboot.data.common.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 跨店下单模式。
 * SPLIT_ORDERS：保留现有 App 按店铺分别下单/支付；
 * COMBINED_PAYMENT：预留平台收付通合单模式。
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "yeah-mall.order")
public class CrossShopOrderProperties {

    private String crossShopMode = "SPLIT_ORDERS";

    /**
     * 合单模式平台佣金比例，0-30 的整数
     */
    private Integer platformCommissionRate = 0;

    /**
     * 合单模式是否冻结到订单完成/售后结束；默认 true
     */
    private Boolean freezeEnabled = true;

    public boolean isSplitOrders() {
        return "SPLIT_ORDERS".equalsIgnoreCase(crossShopMode);
    }

    public boolean isCombinedPayment() {
        return "COMBINED_PAYMENT".equalsIgnoreCase(crossShopMode);
    }
}