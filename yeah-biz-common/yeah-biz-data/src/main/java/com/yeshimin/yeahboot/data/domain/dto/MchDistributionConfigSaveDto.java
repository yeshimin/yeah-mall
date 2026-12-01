package com.yeshimin.yeahboot.data.domain.dto;

import lombok.Data;

import javax.validation.constraints.DecimalMax;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * 商家分销配置保存
 */
@Data
public class MchDistributionConfigSaveDto {

    @NotNull(message = "店铺ID不能为空")
    private Long shopId;

    @NotNull(message = "分销开关不能为空")
    private Boolean isEnabled;

    @NotNull(message = "分销层级不能为空")
    @Min(value = 1, message = "分销层级最小为1")
    @Max(value = 2, message = "分销层级最大为2")
    private Integer levelCount;

    @NotNull(message = "一级费率不能为空")
    @DecimalMin(value = "0.00", message = "一级费率不能小于0")
    @DecimalMax(value = "100.00", message = "一级费率不能大于100")
    private BigDecimal level1Rate;

    @NotNull(message = "二级费率不能为空")
    @DecimalMin(value = "0.00", message = "二级费率不能小于0")
    @DecimalMax(value = "100.00", message = "二级费率不能大于100")
    private BigDecimal level2Rate;

    @NotNull(message = "商品范围不能为空")
    @Min(value = 1, message = "商品范围错误")
    @Max(value = 2, message = "商品范围错误")
    private Integer productScope;

    @NotNull(message = "冻结天数不能为空")
    @Min(value = 0, message = "冻结天数不能小于0")
    @Max(value = 365, message = "冻结天数不能大于365")
    private Integer freezeDays;

    @NotNull(message = "最低打款金额不能为空")
    @DecimalMin(value = "0.00", message = "最低打款金额不能小于0")
    private BigDecimal minPayoutAmount;

    @NotNull(message = "申请审核开关不能为空")
    private Boolean applyAudit;

    private String remark;
}
