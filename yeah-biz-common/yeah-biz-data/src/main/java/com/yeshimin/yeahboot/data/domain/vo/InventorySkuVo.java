package com.yeshimin.yeahboot.data.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 商家库存列表行。
 */
@Data
public class InventorySkuVo {

    private Long id;

    private Long skuId;

    private Long shopId;

    private Long spuId;

    private String spuName;

    private String skuName;

    private String name;

    private String specCode;

    private Integer physical;

    private Integer available;

    private Integer locked;

    private Integer warningThreshold;

    /**
     * normal/warning/out
     */
    private String status;

    private LocalDateTime updateTime;
}
