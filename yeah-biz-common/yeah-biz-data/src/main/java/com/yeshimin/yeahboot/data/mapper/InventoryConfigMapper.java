package com.yeshimin.yeahboot.data.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yeshimin.yeahboot.data.domain.entity.InventoryConfigEntity;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface InventoryConfigMapper extends BaseMapper<InventoryConfigEntity> {

    @Insert("INSERT INTO s_inventory_config (shop_id, warning_threshold) "
            + "VALUES (#{shopId}, #{warningThreshold}) "
            + "ON DUPLICATE KEY UPDATE warning_threshold = VALUES(warning_threshold)")
    int upsert(@Param("shopId") Long shopId, @Param("warningThreshold") Integer warningThreshold);
}
