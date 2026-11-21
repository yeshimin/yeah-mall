package com.yeshimin.yeahboot.merchant.domain.dto;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 退货退款确认收货DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ConfirmReturnReceiveDto extends BaseDomain {

    /**
     * 订单ID
     */
    @NotNull(message = "订单ID不能为空")
    private Long orderId;

    /**
     * 收货备注
     */
    @Size(max = 200, message = "收货备注不能超过200个字符")
    private String remark;
}