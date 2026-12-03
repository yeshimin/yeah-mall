package com.yeshimin.yeahboot.admin.domain.dto;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 商家支付配置审核参数
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PaymentChannelReviewDto extends BaseDomain {

    @NotNull(message = "支付配置ID不能为空")
    private Long id;

    @Size(max = 255, message = "审核备注不能超过255个字符")
    private String remark;
}