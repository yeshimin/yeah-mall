package com.yeshimin.yeahboot.data.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yeshimin.yeahboot.data.domain.entity.ProductSkuEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface ProductSkuMapper extends BaseMapper<ProductSkuEntity> {

    /**
     * 扣减库存
     */
    boolean occurStock(@Param("id") Long id, @Param("quantity") Integer quantity);

    /**
     * 增加库存
     */
    boolean increaseStock(@Param("id") Long id, @Param("quantity") Integer quantity);

    /**
     * 锁定源SKU行，供库存变更与流水在同一事务内执行。
     */
    ProductSkuEntity findOneByIdForUpdate(@Param("id") Long id);

    /**
     * 条件变更可售与锁定库存，禁止任一余额变为负数。
     */
    int changeStockAndLocked(@Param("id") Long id,
                             @Param("availableDelta") Integer availableDelta,
                             @Param("lockedDelta") Integer lockedDelta);
}
