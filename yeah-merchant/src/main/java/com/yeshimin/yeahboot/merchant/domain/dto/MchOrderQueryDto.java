package com.yeshimin.yeahboot.merchant.domain.dto;

import com.yeshimin.yeahboot.common.common.config.mybatis.QueryField;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.common.common.validation.EnumValue;
import com.yeshimin.yeahboot.common.controller.validation.Query;
import com.yeshimin.yeahboot.data.common.enums.AfterSaleStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.OrderStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.OrderTypeEnum;
import com.yeshimin.yeahboot.data.common.enums.RefundStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.RefundTypeEnum;
import com.yeshimin.yeahboot.merchant.domain.base.ShopDataBaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/**
 * 商家查询店铺订单DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MchOrderQueryDto extends ShopDataBaseDomain {

    /**
     * 订单ID（用于导出等场景的稳定排序）
     */
    @QueryField(type = QueryField.Type.EQ)
    private Long id;

    /**
     * 订单编号
     */
    @QueryField(type = QueryField.Type.LIKE)
    private String orderNo;

    /**
     * 订单状态
     */
    @QueryField(type = QueryField.Type.EQ)
    @EnumValue(enumClass = OrderStatusEnum.class, groups = Query.class, message = "订单状态不正确")
    private String status;

    /**
     * 退款状态
     */
    @QueryField(type = QueryField.Type.EQ)
    @EnumValue(enumClass = RefundStatusEnum.class, groups = Query.class, message = "退款状态不正确")
    private String refundStatus;

    /**
     * 是否仅查询退款申请中或退款处理中的订单
     */
    private Boolean refundPending;

    /**
     * 售后类型：见【售后类型枚举】
     */
    @QueryField(type = QueryField.Type.EQ)
    @EnumValue(enumClass = RefundTypeEnum.class, groups = Query.class, message = "售后类型不正确")
    private Integer refundType;

    /**
     * 售后状态
     */
    @QueryField(type = QueryField.Type.EQ)
    @EnumValue(enumClass = AfterSaleStatusEnum.class, groups = Query.class, message = "售后状态不正确")
    private String afterSaleStatus;

    /**
     * 是否已评价
     */
    @QueryField(type = QueryField.Type.EQ)
    private Boolean isReviewed;

    /**
     * 订单创建时间（兼容旧参数 createTime[0]/createTime[1]）
     */
    private String[] createTime;

    /**
     * 订单创建开始时间，包含开始时刻
     */
    private LocalDateTime createTimeStart;

    /**
     * 订单创建结束时间，包含结束时刻
     */
    private LocalDateTime createTimeEnd;

    /**
     * 支付成功时间（兼容旧参数 paySuccessTime[0]/paySuccessTime[1]）
     */
    private String[] paySuccessTime;

    /**
     * 支付成功开始时间，包含开始时刻
     */
    private LocalDateTime paySuccessTimeStart;

    /**
     * 支付成功结束时间，包含结束时刻
     */
    private LocalDateTime paySuccessTimeEnd;

    /**
     * 订单类型：见【订单类型枚举】
     */
    @QueryField(type = QueryField.Type.EQ)
    @EnumValue(enumClass = OrderTypeEnum.class, groups = Query.class, message = "订单类型不正确")
    private Integer orderType;

    /**
     * 统一列表与导出的日期口径：新参数优先，旧参数按日期或日期时间兼容。
     */
    public void normalizeDateRanges() {
        LocalDateTime[] createRange = normalizeRange(createTime, createTimeStart, createTimeEnd, "下单时间");
        this.createTimeStart = createRange == null ? null : createRange[0];
        this.createTimeEnd = createRange == null ? null : createRange[1];
        LocalDateTime[] payRange = normalizeRange(paySuccessTime, paySuccessTimeStart, paySuccessTimeEnd, "支付时间");
        this.paySuccessTimeStart = payRange == null ? null : payRange[0];
        this.paySuccessTimeEnd = payRange == null ? null : payRange[1];
    }

    private LocalDateTime[] normalizeRange(String[] legacyValues, LocalDateTime start, LocalDateTime end,
                                           String label) {
        if (start != null || end != null) {
            if (start == null || end == null) {
                throw new BaseException("请完整选择" + label);
            }
            if (start.isAfter(end)) {
                throw new BaseException(label + "开始时间不能晚于结束时间");
            }
            return new LocalDateTime[]{start, end};
        }
        if (legacyValues == null || legacyValues.length == 0) {
            return null;
        }
        if (legacyValues.length != 2) {
            throw new BaseException(label + "参数不正确");
        }
        LocalDateTime begin = parseLegacyTime(legacyValues[0], false, label);
        LocalDateTime finish = parseLegacyTime(legacyValues[1], true, label);
        if (begin.isAfter(finish)) {
            throw new BaseException(label + "开始时间不能晚于结束时间");
        }
        return new LocalDateTime[]{begin, finish};
    }

    private LocalDateTime parseLegacyTime(String value, boolean endOfDay, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new BaseException("请完整选择" + label);
        }
        String text = value.trim();
        try {
            if (text.length() == 10) {
                LocalDate date = LocalDate.parse(text);
                return endOfDay ? date.atTime(23, 59, 59) : date.atStartOfDay();
            }
            return LocalDateTime.parse(text.replace(' ', 'T'));
        } catch (DateTimeParseException ex) {
            throw new BaseException(label + "格式不正确");
        }
    }
}
