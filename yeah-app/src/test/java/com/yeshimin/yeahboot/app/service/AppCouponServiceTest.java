package com.yeshimin.yeahboot.app.service;

import com.yeshimin.yeahboot.data.domain.entity.MchCouponEntity;
import com.yeshimin.yeahboot.data.repository.MchCouponRepo;
import com.yeshimin.yeahboot.data.repository.MemberCouponRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppCouponServiceTest {

    @Mock
    private MchCouponRepo mchCouponRepo;
    @Mock
    private MemberCouponRepo memberCouponRepo;
    @Mock
    private MallAppContextService mallAppContextService;
    @InjectMocks
    private AppCouponService appCouponService;

    @Test
    void receiveLocksCouponBeforeCountingAndConditionalDeduction() {
        LocalDateTime now = LocalDateTime.now();
        MchCouponEntity coupon = new MchCouponEntity();
        coupon.setId(1L);
        coupon.setShopId(10L);
        coupon.setIsEnabled(true);
        coupon.setBeginTime(now.minusMinutes(1));
        coupon.setEndTime(now.plusMinutes(10));
        coupon.setQuantity(10);
        coupon.setReceived(0);
        coupon.setPerLimit(1);
        when(mchCouponRepo.findOneByIdForUpdate(1L)).thenReturn(coupon);
        when(memberCouponRepo.countByMemberIdAndCouponId(7L, 1L)).thenReturn(0L);
        when(mchCouponRepo.receiveCoupon(1L, 1)).thenReturn(1);

        appCouponService.receive(7L, 1L);

        InOrder order = inOrder(mchCouponRepo, memberCouponRepo);
        order.verify(mchCouponRepo).findOneByIdForUpdate(1L);
        order.verify(memberCouponRepo).countByMemberIdAndCouponId(7L, 1L);
        order.verify(mchCouponRepo).receiveCoupon(1L, 1);
    }
}
