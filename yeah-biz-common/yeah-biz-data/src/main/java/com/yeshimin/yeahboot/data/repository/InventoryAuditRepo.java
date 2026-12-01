package com.yeshimin.yeahboot.data.repository;

import com.yeshimin.yeahboot.data.domain.entity.GroupBuySkuEntity;
import com.yeshimin.yeahboot.data.domain.entity.PointsSkuEntity;
import com.yeshimin.yeahboot.data.domain.entity.SeckillSkuEntity;
import com.yeshimin.yeahboot.data.mapper.InventoryAuditMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class InventoryAuditRepo {

    private final InventoryAuditMapper inventoryAuditMapper;

    public SeckillSkuEntity lockSeckillSku(Long id) {
        return this.inventoryAuditMapper.lockSeckillSku(id);
    }

    public GroupBuySkuEntity lockGroupBuySku(Long id) {
        return this.inventoryAuditMapper.lockGroupBuySku(id);
    }

    public PointsSkuEntity lockPointsSku(Long id) {
        return this.inventoryAuditMapper.lockPointsSku(id);
    }
}
