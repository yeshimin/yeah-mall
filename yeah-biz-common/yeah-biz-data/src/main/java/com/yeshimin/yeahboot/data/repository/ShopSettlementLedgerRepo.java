package com.yeshimin.yeahboot.data.repository;

import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.yeshimin.yeahboot.data.domain.entity.ShopSettlementLedgerEntity;
import com.yeshimin.yeahboot.data.mapper.ShopSettlementLedgerMapper;
import org.springframework.stereotype.Repository;

import java.util.Map;

/**
 * 商家结算台账仓储
 */
@Repository
public class ShopSettlementLedgerRepo
        extends BaseRepo<ShopSettlementLedgerMapper, ShopSettlementLedgerEntity> {

    /** 同条件 SQL 汇总，订单数按去重订单号统计。 */
    public Map<String, Object> exportSummary(QueryWrapper<ShopSettlementLedgerEntity> wrapper) {
        wrapper.select("COUNT(*) AS ledgerCount",
                "COALESCE(COUNT(DISTINCT NULLIF(order_no, '')), 0) AS orderCount",
                "COALESCE(SUM(gross_amount), 0) AS grossAmount",
                "COALESCE(SUM(commission_amount), 0) AS platformCommission",
                "COALESCE(SUM(amount), 0) AS amount");
        return getBaseMapper().selectMaps(wrapper).get(0);
    }

    /**
     * 查询指定业务台账
     */
    public ShopSettlementLedgerEntity findOneByBiz(String bizType, Long bizId) {
        return lambdaQuery()
                .eq(ShopSettlementLedgerEntity::getBizType, bizType)
                .eq(ShopSettlementLedgerEntity::getBizId, bizId)
                .one();
    }
}
