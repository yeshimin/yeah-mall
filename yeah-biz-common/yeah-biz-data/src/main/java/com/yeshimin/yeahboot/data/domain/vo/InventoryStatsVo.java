package com.yeshimin.yeahboot.data.domain.vo;

import lombok.Data;

/**
 * 商家库存统计。
 */
@Data
public class InventoryStatsVo {

    private long skuCount;

    private long physical;

    private long available;

    private long locked;

    private long warningCount;

    private long outCount;
}
