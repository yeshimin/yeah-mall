package com.yeshimin.yeahboot.data.repository;

import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionCommissionEntity;
import com.yeshimin.yeahboot.data.mapper.MchDistributionCommissionMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public class MchDistributionCommissionRepo
        extends BaseRepo<MchDistributionCommissionMapper, MchDistributionCommissionEntity> {

    public List<MchDistributionCommissionEntity> listByShopId(Long shopId) {
        return lambdaQuery().eq(MchDistributionCommissionEntity::getShopId, shopId).list();
    }

    public List<MchDistributionCommissionEntity> listByPromoter(Long shopId, Long promoterMemberId) {
        return lambdaQuery()
                .eq(MchDistributionCommissionEntity::getShopId, shopId)
                .eq(MchDistributionCommissionEntity::getPromoterMemberId, promoterMemberId)
                .list();
    }

    public MchDistributionCommissionEntity findByItemPromoterLevelType(
            Long orderItemId, Long promoterMemberId, Integer level, Integer commissionType) {
        return lambdaQuery()
                .eq(MchDistributionCommissionEntity::getOrderItemId, orderItemId)
                .eq(MchDistributionCommissionEntity::getPromoterMemberId, promoterMemberId)
                .eq(MchDistributionCommissionEntity::getLevel, level)
                .eq(MchDistributionCommissionEntity::getCommissionType, commissionType)
                .one();
    }

    public long countByOrderId(Long orderId) {
        return lambdaQuery().eq(MchDistributionCommissionEntity::getOrderId, orderId).count();
    }

    public List<MchDistributionCommissionEntity> listByOrderId(Long orderId) {
        return lambdaQuery().eq(MchDistributionCommissionEntity::getOrderId, orderId).list();
    }

    public List<MchDistributionCommissionEntity> listByOrderIdAndType(Long orderId, Integer commissionType) {
        return lambdaQuery()
                .eq(MchDistributionCommissionEntity::getOrderId, orderId)
                .eq(MchDistributionCommissionEntity::getCommissionType, commissionType)
                .list();
    }

    public List<MchDistributionCommissionEntity> listByPayoutId(Long payoutId) {
        return lambdaQuery().eq(MchDistributionCommissionEntity::getPayoutId, payoutId).list();
    }

    public List<MchDistributionCommissionEntity> listByPromoterAndStatus(
            Long shopId, Long promoterMemberId, String status) {
        return lambdaQuery()
                .eq(MchDistributionCommissionEntity::getShopId, shopId)
                .eq(MchDistributionCommissionEntity::getPromoterMemberId, promoterMemberId)
                .eq(MchDistributionCommissionEntity::getStatus, status)
                .list();
    }

    /**
     * 锁定推广员全部佣金，供退款、打款和取消打款按统一顺序串行修改状态。
     */
    public List<MchDistributionCommissionEntity> listByPromoterForUpdate(
            Long shopId, Long promoterMemberId) {
        return lambdaQuery()
                .eq(MchDistributionCommissionEntity::getShopId, shopId)
                .eq(MchDistributionCommissionEntity::getPromoterMemberId, promoterMemberId)
                .orderByAsc(MchDistributionCommissionEntity::getId)
                .last("FOR UPDATE")
                .list();
    }

    public BigDecimal sumAmountByShopAndStatus(Long shopId, String status) {
        List<MchDistributionCommissionEntity> list = lambdaQuery()
                .eq(MchDistributionCommissionEntity::getShopId, shopId)
                .eq(MchDistributionCommissionEntity::getStatus, status)
                .select(MchDistributionCommissionEntity::getAmount)
                .list();
        return list.stream()
                .map(MchDistributionCommissionEntity::getAmount)
                .filter(value -> value != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal sumAmountByPromoterAndStatus(Long shopId, Long promoterMemberId, String status) {
        List<MchDistributionCommissionEntity> list = lambdaQuery()
                .eq(MchDistributionCommissionEntity::getShopId, shopId)
                .eq(MchDistributionCommissionEntity::getPromoterMemberId, promoterMemberId)
                .eq(MchDistributionCommissionEntity::getStatus, status)
                .select(MchDistributionCommissionEntity::getAmount)
                .list();
        return list.stream()
                .map(MchDistributionCommissionEntity::getAmount)
                .filter(value -> value != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
