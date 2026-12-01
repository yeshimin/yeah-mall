package com.yeshimin.yeahboot.data.repository;

import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionRelationEntity;
import com.yeshimin.yeahboot.data.mapper.MchDistributionRelationMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MchDistributionRelationRepo extends BaseRepo<MchDistributionRelationMapper, MchDistributionRelationEntity> {

    public MchDistributionRelationEntity findByShopIdAndInviteeMemberId(Long shopId, Long inviteeMemberId) {
        return lambdaQuery()
                .eq(MchDistributionRelationEntity::getShopId, shopId)
                .eq(MchDistributionRelationEntity::getInviteeMemberId, inviteeMemberId)
                .one();
    }

    public long countByShopId(Long shopId) {
        return lambdaQuery().eq(MchDistributionRelationEntity::getShopId, shopId).count();
    }

    public List<MchDistributionRelationEntity> listByShopId(Long shopId) {
        return lambdaQuery().eq(MchDistributionRelationEntity::getShopId, shopId).list();
    }

    public long countByShopIdAndPromoterMemberId(Long shopId, Long promoterMemberId) {
        return lambdaQuery()
                .eq(MchDistributionRelationEntity::getShopId, shopId)
                .eq(MchDistributionRelationEntity::getPromoterMemberId, promoterMemberId)
                .count();
    }

    public List<MchDistributionRelationEntity> listByInviteeMemberId(Long inviteeMemberId) {
        return lambdaQuery()
                .eq(MchDistributionRelationEntity::getInviteeMemberId, inviteeMemberId)
                .list();
    }

    public List<MchDistributionRelationEntity> listByShopIdAndPromoterMemberId(
            Long shopId, Long promoterMemberId) {
        return lambdaQuery()
                .eq(MchDistributionRelationEntity::getShopId, shopId)
                .eq(MchDistributionRelationEntity::getPromoterMemberId, promoterMemberId)
                .list();
    }
}
