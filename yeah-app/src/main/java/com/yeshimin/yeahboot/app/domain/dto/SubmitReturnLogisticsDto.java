package com.yeshimin.yeahboot.app.domain.dto;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 回填退货物流DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SubmitReturnLogisticsDto extends BaseDomain {

    /**
     * 订单ID
     */
    @NotNull(message = "订单ID不能为空")
    private Long orderId;

    /**
     * 退货物流公司编码
     */
    @NotBlank(message = "物流公司不能为空")
    private String deliveryProviderCode;

    /**
     * 退货物流单号
     */
    @NotBlank(message = "退货物流单号不能为空")
    @Size(max = 32, message = "退货物流单号不能超过32个字符")
    private String trackingNo;
}