package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.data.domain.base.ShopConditionBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 店铺分销配置
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_mch_distribution_config")
public class MchDistributionConfigEntity extends ShopConditionBaseEntity<MchDistributionConfigEntity> {

    /**
     * 是否启用分销
     */
    private Boolean isEnabled;

    /**
     * 分销层级：1 一级，2 二级
     */
    private Integer levelCount;

    /**
     * 一级佣金比例，单位百分比
     */
    private BigDecimal level1Rate;

    /**
     * 二级佣金比例，单位百分比
     */
    private BigDecimal level2Rate;

    /**
     * 商品范围：1 全部商品，2 指定商品
     */
    private Integer productScope;

    /**
     * 订单完成后冻结天数
     */
    private Integer freezeDays;

    /**
     * 最低打款金额
     */
    private BigDecimal minPayoutAmount;

    /**
     * 推广员申请是否需要审核
     */
    private Boolean applyAudit;

    /**
     * 备注
     */
    private String remark;
}
