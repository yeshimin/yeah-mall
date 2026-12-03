package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.common.domain.base.ConditionBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 运费模板省份覆盖
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_freight_template_region")
public class FreightTemplateRegionEntity extends ConditionBaseEntity<FreightTemplateRegionEntity> {

    /**
     * 运费模板ID
     */
    private Long templateId;

    /**
     * 省份编码
     */
    private String provinceCode;

    /**
     * 省份名称
     */
    private String provinceName;

    /**
     * 省份固定运费
     */
    private BigDecimal fee;

    /**
     * 省份满额免邮门槛，空时继承模板
     */
    private BigDecimal freeThreshold;
}