package com.yeshimin.yeahboot.common.common.properties;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;

@Slf4j
@Data
@Configuration
@ConfigurationProperties(prefix = "manticore-search")
public class ManticoreSearchProperties {

    @PostConstruct
    public void init() {
        log.info("init [manticore-search] properties, enabled: {}, basePath: {}", enabled, basePath);
    }

    /**
     * 是否启用 Manticore，默认关闭并降级业务库
     */
    private boolean enabled = false;

    private String basePath;
}
