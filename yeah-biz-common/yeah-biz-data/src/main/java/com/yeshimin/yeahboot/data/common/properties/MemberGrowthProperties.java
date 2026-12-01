package com.yeshimin.yeahboot.data.common.properties;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;

/**
 * 会员成长值相关配置。
 */
@Slf4j
@Data
@Configuration
@ConfigurationProperties(prefix = "yeah-mall.member.growth")
public class MemberGrowthProperties {

    /**
     * 订单确认收货后延迟发放成长值的天数，独立于店铺结算账期。
     */
    private int releaseDelayDays = 7;

    @PostConstruct
    public void init() {
        if (releaseDelayDays < 0) {
            throw new IllegalStateException("yeah-mall.member.growth.release-delay-days 不能小于 0");
        }
        log.info("init [yeah-mall.member.growth] properties, releaseDelayDays: {}", releaseDelayDays);
    }
}
