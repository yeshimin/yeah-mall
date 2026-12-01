package com.yeshimin.yeahboot.data.repository;

import com.yeshimin.yeahboot.data.common.consts.InventoryConsts;
import com.yeshimin.yeahboot.data.domain.entity.InventoryConfigEntity;
import com.yeshimin.yeahboot.data.mapper.InventoryConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class InventoryConfigRepo {

    private final InventoryConfigMapper inventoryConfigMapper;

    public int warningThreshold(Long shopId) {
        InventoryConfigEntity config = this.inventoryConfigMapper.selectById(shopId);
        return config == null || config.getWarningThreshold() == null
                ? InventoryConsts.DEFAULT_WARNING_THRESHOLD : config.getWarningThreshold();
    }

    public InventoryConfigEntity saveThreshold(Long shopId, Integer warningThreshold) {
        inventoryConfigMapper.upsert(shopId, warningThreshold);
        InventoryConfigEntity config = inventoryConfigMapper.selectById(shopId);
        if (config == null) {
            throw new IllegalStateException("库存预警阈值保存失败");
        }
        return config;
    }
}
