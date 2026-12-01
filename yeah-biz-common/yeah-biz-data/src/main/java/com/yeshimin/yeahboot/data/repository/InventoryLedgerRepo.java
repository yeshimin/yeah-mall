package com.yeshimin.yeahboot.data.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.data.domain.dto.InventoryLedgerQueryDto;
import com.yeshimin.yeahboot.data.domain.dto.InventoryShopQueryDto;
import com.yeshimin.yeahboot.data.domain.dto.InventorySkuQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.InventoryLedgerEntity;
import com.yeshimin.yeahboot.data.domain.vo.InventoryLedgerVo;
import com.yeshimin.yeahboot.data.domain.vo.InventoryShopSummaryVo;
import com.yeshimin.yeahboot.data.domain.vo.InventorySkuVo;
import com.yeshimin.yeahboot.data.domain.vo.InventoryStatsVo;
import com.yeshimin.yeahboot.data.mapper.InventoryLedgerMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 库存流水只提供查询与追加，不暴露修改/删除方法。
 */
@Repository
@RequiredArgsConstructor
public class InventoryLedgerRepo {

    private final InventoryLedgerMapper inventoryLedgerMapper;

    public InventoryLedgerEntity findByKey(String idempotentKey) {
        LambdaQueryWrapper<InventoryLedgerEntity> wrapper = new LambdaQueryWrapper<InventoryLedgerEntity>()
                .eq(InventoryLedgerEntity::getIdempotentKey, idempotentKey);
        return inventoryLedgerMapper.selectOne(wrapper);
    }

    public boolean insert(InventoryLedgerEntity ledger) {
        return inventoryLedgerMapper.insert(ledger) == 1;
    }

    public IPage<InventorySkuVo> querySkus(Page<InventorySkuVo> page, InventorySkuQueryDto query) {
        return this.inventoryLedgerMapper.querySkus(page, query);
    }

    public InventoryStatsVo statsByShop(Long shopId) {
        return this.inventoryLedgerMapper.statsByShop(shopId);
    }

    public IPage<InventoryLedgerVo> queryLedger(Page<InventoryLedgerVo> page, InventoryLedgerQueryDto query) {
        return this.inventoryLedgerMapper.queryLedger(page, query);
    }

    public InventoryLedgerVo detail(Long id, Long shopId) {
        return this.inventoryLedgerMapper.detail(id, shopId);
    }

    public IPage<InventoryShopSummaryVo> queryShops(Page<InventoryShopSummaryVo> page, InventoryShopQueryDto query) {
        return this.inventoryLedgerMapper.queryShops(page, query);
    }
}
