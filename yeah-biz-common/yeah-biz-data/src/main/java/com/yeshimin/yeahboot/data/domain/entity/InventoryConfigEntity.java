package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 店铺库存预警配置。
 */
@Data
@TableName("s_inventory_config")
public class InventoryConfigEntity {

    @TableId(type = IdType.INPUT)
    private Long shopId;

    private Integer warningThreshold;
}
