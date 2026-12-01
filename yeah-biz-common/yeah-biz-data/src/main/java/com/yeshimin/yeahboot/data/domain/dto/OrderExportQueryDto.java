package com.yeshimin.yeahboot.data.domain.dto;

import lombok.Data;

import java.time.LocalDateTime;

/** 订单导出筛选。商家端 shopId 必须经过店铺归属校验，平台端可使用 mchId。 */
@Data
public class OrderExportQueryDto {
    private Long mchId;
    private Long shopId;
    private Long id;
    private String orderNo;
    private String status;
    private String refundStatus;
    private Boolean refundPending;
    private Integer refundType;
    private String afterSaleStatus;
    private Boolean isReviewed;
    private Integer orderType;
    private LocalDateTime createTimeStart;
    private LocalDateTime createTimeEnd;
    private LocalDateTime paySuccessTimeStart;
    private LocalDateTime paySuccessTimeEnd;
}
