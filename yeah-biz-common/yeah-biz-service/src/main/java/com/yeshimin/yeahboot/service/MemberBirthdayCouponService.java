package com.yeshimin.yeahboot.service;

import cn.hutool.core.bean.BeanUtil;
import com.yeshimin.yeahboot.common.common.consts.CommonConsts;
import com.yeshimin.yeahboot.data.common.enums.MemberCouponReceiveChannelEnum;
import com.yeshimin.yeahboot.data.domain.entity.MchCouponEntity;
import com.yeshimin.yeahboot.data.domain.entity.MemberCouponEntity;
import com.yeshimin.yeahboot.data.domain.entity.MemberEntity;
import com.yeshimin.yeahboot.data.repository.MchCouponRepo;
import com.yeshimin.yeahboot.data.repository.MemberCouponRepo;
import com.yeshimin.yeahboot.data.repository.MemberRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemberBirthdayCouponService {

    private final MchCouponRepo mchCouponRepo;
    private final MemberCouponRepo memberCouponRepo;
    private final MemberRepo memberRepo;

    @Transactional(rollbackFor = Exception.class)
    public int grantToday() {
        LocalDate today = LocalDate.now();
        List<MchCouponEntity> coupons = mchCouponRepo.lambdaQuery()
                .eq(MchCouponEntity::getIsBirthdayCoupon, true)
                .eq(MchCouponEntity::getIsEnabled, true).list();
        if (coupons.isEmpty()) {
            return 0;
        }
        List<MemberEntity> members = new ArrayList<>(this.findBirthdayMembers(today));
        if (today.getMonthValue() == 2 && today.getDayOfMonth() == 28 && !today.isLeapYear()) {
            members.addAll(this.findBirthdayMembers(LocalDate.of(2000, 2, 29)));
        }
        int granted = 0;
        for (MchCouponEntity candidate : coupons) {
            MchCouponEntity coupon = mchCouponRepo.findOneByIdForUpdate(candidate.getId());
            if (coupon == null || !Boolean.TRUE.equals(coupon.getIsEnabled())
                    || !Boolean.TRUE.equals(coupon.getIsBirthdayCoupon())) {
                continue;
            }
            int validDays = coupon.getBirthdayValidDays() == null || coupon.getBirthdayValidDays() <= 0
                    ? 7 : coupon.getBirthdayValidDays();
            LocalDateTime begin = today.atStartOfDay();
            LocalDateTime end = today.plusDays(validDays).atStartOfDay();
            for (MemberEntity member : members) {
                if (coupon.getReceived() != null && coupon.getQuantity() != null
                        && coupon.getReceived() >= coupon.getQuantity()) {
                    break;
                }
                long exists = memberCouponRepo.lambdaQuery()
                        .eq(MemberCouponEntity::getMemberId, member.getId())
                        .eq(MemberCouponEntity::getCouponId, coupon.getId())
                        .eq(MemberCouponEntity::getBirthdayGrantYear, today.getYear()).count();
                if (exists > 0) {
                    continue;
                }
                if (mchCouponRepo.receiveCoupon(coupon.getId(), 1) == 0) {
                    break;
                }
                MemberCouponEntity memberCoupon = BeanUtil.copyProperties(coupon, MemberCouponEntity.class,
                        CommonConsts.COPY_IGNORE_FIELDS);
                memberCoupon.setMemberId(member.getId());
                memberCoupon.setCouponId(coupon.getId());
                memberCoupon.setReceiveChannel(MemberCouponReceiveChannelEnum.BIRTHDAY_GRANT.getIntValue());
                memberCoupon.setBirthdayGrantYear(today.getYear());
                memberCoupon.setBeginTime(begin);
                memberCoupon.setEndTime(end);
                memberCoupon.setIsUsed(false);
                memberCouponRepo.save(memberCoupon);
                granted++;
            }
        }
        return granted;
    }

    private List<MemberEntity> findBirthdayMembers(LocalDate date) {
        return memberRepo.lambdaQuery().isNotNull(MemberEntity::getBirthday)
                .apply("MONTH(birthday) = {0}", date.getMonthValue())
                .apply("DAY(birthday) = {0}", date.getDayOfMonth()).list();
    }
}
