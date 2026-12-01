package com.yeshimin.yeahboot.data.domain.dto;

import com.yeshimin.yeahboot.common.common.validation.EnumValue;
import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import com.yeshimin.yeahboot.data.common.enums.SettlementLedgerBizTypeEnum;
import com.yeshimin.yeahboot.data.common.enums.SettlementLedgerStatusEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 商家结算台账查询参数
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SettlementLedgerQueryDto extends BaseDomain {

    /**
     * 店铺ID
     */
    private Long shopId;

    /**
     * 订单编号
     */
    private String orderNo;

    /**
     * 业务类型：1订单收入，2退款冲减，3人工调整
     */
    @EnumValue(enumClass = SettlementLedgerBizTypeEnum.class, message = "业务类型不正确")
    private String bizType;

    /**
     * 台账状态
     */
    @EnumValue(enumClass = SettlementLedgerStatusEnum.class, message = "台账状态不正确")
    private String status;

    /**
     * 结算批次编号
     */
    private String settlementNo;

    /** 台账创建时间范围（列表与导出共用） */
    private LocalDateTime createTimeStart;

    private LocalDateTime createTimeEnd;

    /** 结算时间范围 */
    private LocalDateTime settledTimeStart;

    private LocalDateTime settledTimeEnd;
}
