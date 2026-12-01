package com.yeshimin.yeahboot.data.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 平台店铺库存汇总。
 */
@Data
public class InventoryShopSummaryVo {

    private Long shopId;

    private String shopName;

    private long skuCount;

    private long physical;

    private long locked;

    private long available;

    private long warningCount;

    private long outCount;

    /**
     * normal/warning/danger
     */
    private String status;

    private LocalDateTime updateTime;
}
