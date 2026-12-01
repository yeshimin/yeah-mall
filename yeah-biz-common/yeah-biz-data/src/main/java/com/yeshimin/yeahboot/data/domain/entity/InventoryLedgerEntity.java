package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 只追加库存流水。实体不提供逻辑删除或更新审计字段。
 */
@Data
@TableName("s_inventory_ledger")
public class InventoryLedgerEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 库存池：SOURCE/SECKILL/GROUP_BUY/POINTS
     */
    private String poolType;

    /**
     * 库存池内SKU ID
     */
    private Long poolSkuId;

    private Long shopId;

    private Long spuId;

    /**
     * 源SKU ID；积分独立池没有源SKU时为空
     */
    private Long skuId;

    private String bizType;

    private String bizNo;

    /**
     * 全局唯一幂等键
     */
    private String idempotentKey;

    private Integer physicalBefore;

    private Integer physicalAfter;

    /**
     * 账面变化，等于可售变化加锁定变化
     */
    private Integer delta;

    private Integer availableBefore;

    private Integer availableAfter;

    private Integer availableDelta;

    private Integer lockedBefore;

    private Integer lockedAfter;

    private Integer lockedDelta;

    private String operatorType;

    private Long operatorId;

    private String operatorName;

    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
