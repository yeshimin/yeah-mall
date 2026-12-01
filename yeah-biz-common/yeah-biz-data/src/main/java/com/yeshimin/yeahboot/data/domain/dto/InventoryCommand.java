package com.yeshimin.yeahboot.data.domain.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 库存服务内部变更命令。
 */
@Data
@Builder
public class InventoryCommand {

    private Long shopId;

    private String poolType;

    private Long poolSkuId;

    private Long skuId;

    private Long spuId;

    private String bizType;

    private String bizNo;

    private String idempotentKey;

    private Integer availableDelta;

    private Integer lockedDelta;

    /**
     * 盘点或绝对调整时的目标可售库存；空表示按delta变更
     */
    private Integer targetAvailable;

    /**
     * 盘点或绝对调整时的目标锁定库存；空表示按delta变更
     */
    private Integer targetLocked;

    private Integer quantity;

    private Integer actualPhysical;

    private Integer targetPhysical;

    private String operatorType;

    private Long operatorId;

    private String operatorName;

    private String remark;
}
