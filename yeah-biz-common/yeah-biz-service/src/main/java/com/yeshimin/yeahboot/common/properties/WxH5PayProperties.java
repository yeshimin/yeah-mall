package com.yeshimin.yeahboot.common.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 微信 H5 支付配置。
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "yeah-boot.payment.wxpay.h5")
public class WxH5PayProperties {

    private boolean enabled = false;

    private String appId;

    private SceneInfo sceneInfo;

    @Data
    public static class SceneInfo {
        private String type = "Wap";
        private String appName;
        private String appUrl;
    }
}
