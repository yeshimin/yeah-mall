package com.yeshimin.yeahboot.data.domain.vo;

import com.yeshimin.yeahboot.data.domain.entity.InventoryLedgerEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 库存写操作结果，回传本次流水。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class InventoryOperationVo extends InventoryLedgerEntity {

    private Boolean idempotentReplay;
}
