package com.yeshimin.yeahboot.data.mapper;

import com.yeshimin.yeahboot.data.domain.entity.GroupBuySkuEntity;
import com.yeshimin.yeahboot.data.domain.entity.PointsSkuEntity;
import com.yeshimin.yeahboot.data.domain.entity.SeckillSkuEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 独立库存池审计使用的行锁查询，不改变各池原有扣减/释放SQL。
 */
@Mapper
public interface InventoryAuditMapper {

    SeckillSkuEntity lockSeckillSku(@Param("id") Long id);

    GroupBuySkuEntity lockGroupBuySku(@Param("id") Long id);

    PointsSkuEntity lockPointsSku(@Param("id") Long id);
}
