package com.yeshimin.yeahboot.data.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionEventEntity;
import com.yeshimin.yeahboot.data.mapper.MchDistributionEventMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public class MchDistributionEventRepo extends BaseRepo<MchDistributionEventMapper, MchDistributionEventEntity> {

    /**
     * 幂等写入事件：订单类事件依赖唯一索引防重，访问/登录等事件仍按业务需要重复记录。
     */
    public boolean insertIdempotent(MchDistributionEventEntity event) {
        if (event.getId() == null) {
            event.setId(IdWorker.getId());
        }
        return baseMapper.insertIgnore(event) > 0;
    }

    public long countByPromoterAndType(Long shopId, Long promoterMemberId, String eventType) {
        return lambdaQuery()
                .eq(MchDistributionEventEntity::getShopId, shopId)
                .eq(MchDistributionEventEntity::getPromoterMemberId, promoterMemberId)
                .eq(MchDistributionEventEntity::getEventType, eventType)
                .count();
    }

    public long countByShopIdAndType(Long shopId, String eventType) {
        return lambdaQuery()
                .eq(MchDistributionEventEntity::getShopId, shopId)
                .eq(MchDistributionEventEntity::getEventType, eventType)
                .count();
    }

    public BigDecimal sumAmountByShopIdAndType(Long shopId, String eventType) {
        List<MchDistributionEventEntity> list = lambdaQuery()
                .eq(MchDistributionEventEntity::getShopId, shopId)
                .eq(MchDistributionEventEntity::getEventType, eventType)
                .select(MchDistributionEventEntity::getAmount)
                .list();
        return list.stream()
                .map(MchDistributionEventEntity::getAmount)
                .filter(value -> value != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public List<MchDistributionEventEntity> listByShopIdAndPromoterAndType(
            Long shopId, Long promoterMemberId, String eventType) {
        return lambdaQuery()
                .eq(MchDistributionEventEntity::getShopId, shopId)
                .eq(MchDistributionEventEntity::getPromoterMemberId, promoterMemberId)
                .eq(MchDistributionEventEntity::getEventType, eventType)
                .list();
    }

    public List<MchDistributionEventEntity> listByShopIdAndType(Long shopId, String eventType) {
        return lambdaQuery()
                .eq(MchDistributionEventEntity::getShopId, shopId)
                .eq(MchDistributionEventEntity::getEventType, eventType)
                .list();
    }

    public List<MchDistributionEventEntity> listByOrderId(Long orderId) {
        return lambdaQuery().eq(MchDistributionEventEntity::getOrderId, orderId).list();
    }

    public BigDecimal sumAmountByPromoterAndType(Long shopId, Long promoterMemberId, String eventType) {
        LambdaQueryWrapper<MchDistributionEventEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MchDistributionEventEntity::getShopId, shopId)
                .eq(MchDistributionEventEntity::getPromoterMemberId, promoterMemberId)
                .eq(MchDistributionEventEntity::getEventType, eventType)
                .select(MchDistributionEventEntity::getAmount);
        List<MchDistributionEventEntity> list = this.list(wrapper);
        return list.stream()
                .map(MchDistributionEventEntity::getAmount)
                .filter(value -> value != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
