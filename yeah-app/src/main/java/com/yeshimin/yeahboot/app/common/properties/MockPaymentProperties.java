package com.yeshimin.yeahboot.app.common.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 模拟支付配置。默认关闭，仅dev/demo环境允许显式开启。
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "yeah-mall.app.payment.mock")
public class MockPaymentProperties {

    private boolean enabled = false;
}
