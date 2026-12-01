package com.yeshimin.yeahboot.admin.job;

import com.yeshimin.yeahboot.service.MemberBirthdayCouponService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MemberBirthdayCouponJob {

    private final MemberBirthdayCouponService memberBirthdayCouponService;

    @Scheduled(cron = "0 5 0 * * ?")
    public void grantBirthdayCoupons() {
        int count = memberBirthdayCouponService.grantToday();
        if (count > 0) {
            log.info("生日券发放完成，共{}张", count);
        }
    }
}
