package com.yeshimin.yeahboot.data.domain.vo;

import com.yeshimin.yeahboot.data.domain.entity.InventoryLedgerEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 库存流水展示对象。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class InventoryLedgerVo extends InventoryLedgerEntity {

    private String shopName;

    private String spuName;

    private String skuName;

    private String specCode;
}
