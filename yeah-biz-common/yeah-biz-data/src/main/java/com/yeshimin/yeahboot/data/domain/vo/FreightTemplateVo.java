package com.yeshimin.yeahboot.data.domain.vo;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import com.yeshimin.yeahboot.data.domain.entity.FreightTemplateRegionEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class FreightTemplateVo extends BaseDomain {

    private Long id;
    private Long shopId;
    private String name;
    private BigDecimal defaultFee;
    private BigDecimal freeThreshold;
    private Boolean isDefault;
    private Boolean isEnabled;
    private List<FreightTemplateRegionEntity> regions;
}