package com.yeshimin.yeahboot.data.domain.dto;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
public class FreightTemplateRegionDto extends BaseDomain {

    @NotBlank(message = "省份编码不能为空")
    @Size(max = 16, message = "省份编码过长")
    private String provinceCode;

    @NotBlank(message = "省份名称不能为空")
    @Size(max = 32, message = "省份名称过长")
    private String provinceName;

    @NotNull(message = "省份运费不能为空")
    @DecimalMin(value = "0", message = "省份运费不能小于0")
    private BigDecimal fee;

    /**
     * 为空时继承模板满额免邮门槛
     */
    @DecimalMin(value = "0", message = "满额免邮门槛不能小于0")
    private BigDecimal freeThreshold;
}