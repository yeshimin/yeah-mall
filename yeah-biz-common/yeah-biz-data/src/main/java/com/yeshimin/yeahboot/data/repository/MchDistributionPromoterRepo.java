package com.yeshimin.yeahboot.data.repository;

import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPromoterEntity;
import com.yeshimin.yeahboot.data.mapper.MchDistributionPromoterMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MchDistributionPromoterRepo extends BaseRepo<MchDistributionPromoterMapper, MchDistributionPromoterEntity> {

    public MchDistributionPromoterEntity findByShopIdAndMemberId(Long shopId, Long memberId) {
        return lambdaQuery()
                .eq(MchDistributionPromoterEntity::getShopId, shopId)
                .eq(MchDistributionPromoterEntity::getMemberId, memberId)
                .one();
    }

    public MchDistributionPromoterEntity findByInviteCode(String inviteCode) {
        return lambdaQuery()
                .eq(MchDistributionPromoterEntity::getInviteCode, inviteCode)
                .one();
    }

    /**
     * 会员在所有店铺的推广员记录（一个会员可同时是多家店铺的推广员）
     */
    public List<MchDistributionPromoterEntity> listByMemberId(Long memberId) {
        return lambdaQuery()
                .eq(MchDistributionPromoterEntity::getMemberId, memberId)
                .orderByDesc(MchDistributionPromoterEntity::getId)
                .list();
    }

    public List<MchDistributionPromoterEntity> listByShopId(Long shopId) {
        return lambdaQuery().eq(MchDistributionPromoterEntity::getShopId, shopId).list();
    }

    public long countByShopIdAndStatus(Long shopId, String status) {
        return lambdaQuery()
                .eq(MchDistributionPromoterEntity::getShopId, shopId)
                .eq(MchDistributionPromoterEntity::getStatus, status)
                .count();
    }
}
