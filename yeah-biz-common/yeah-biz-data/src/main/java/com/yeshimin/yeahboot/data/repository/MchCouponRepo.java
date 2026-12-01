package com.yeshimin.yeahboot.data.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.domain.dto.CouponCenterQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.MchCouponEntity;
import com.yeshimin.yeahboot.data.domain.vo.CouponVo;
import com.yeshimin.yeahboot.data.mapper.MchCouponMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

@Slf4j
@Repository
@RequiredArgsConstructor
public class MchCouponRepo extends BaseRepo<MchCouponMapper, MchCouponEntity> {

    private final MchCouponMapper mchCouponMapper;

    /**
     * 锁定优惠券行，串行化同一优惠券的领取请求。
     */
    public MchCouponEntity findOneByIdForUpdate(Long id) {
        return mchCouponMapper.selectByIdForUpdate(id);
    }

    /**
     * 查询领券中心优惠券列表
     */
    public Page<CouponVo> queryCenterList(Long userId, Page<CouponVo> page, CouponCenterQueryDto query) {
        return mchCouponMapper.queryCenterList(page, userId, query);
    }

    /**
     * 领取优惠券
     */
    public int receiveCoupon(Long id, Integer count) {
        return mchCouponMapper.receiveCoupon(id, count);
    }

    /**
     * 增加优惠券已占用数量
     */
    public boolean increaseUsed(Long id) {
        return mchCouponMapper.increaseUsed(id) == 1;
    }

    /**
     * 减少优惠券已占用数量
     */
    public boolean decreaseUsed(Long id) {
        return mchCouponMapper.decreaseUsed(id) == 1;
    }
}
