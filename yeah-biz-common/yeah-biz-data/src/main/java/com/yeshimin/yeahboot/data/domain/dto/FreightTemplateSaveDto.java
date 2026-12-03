package com.yeshimin.yeahboot.data.domain.dto;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.Valid;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class FreightTemplateSaveDto extends BaseDomain {

    /**
     * 更新时必填
     */
    private Long id;

    @NotNull(message = "店铺ID不能为空")
    private Long shopId;

    @NotBlank(message = "模板名称不能为空")
    @Size(max = 64, message = "模板名称过长")
    private String name;

    @NotNull(message = "默认运费不能为空")
    @DecimalMin(value = "0", message = "默认运费不能小于0")
    private BigDecimal defaultFee;

    @NotNull(message = "满额免邮门槛不能为空")
    @DecimalMin(value = "0", message = "满额免邮门槛不能小于0")
    private BigDecimal freeThreshold;

    private Boolean isDefault;

    private Boolean isEnabled;

    @Valid
    private List<FreightTemplateRegionDto> regions;
}