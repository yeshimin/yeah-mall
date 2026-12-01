package com.yeshimin.yeahboot.data.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * App 我推广的店铺（多店铺列表项，数据按店铺严格隔离）
 */
@Data
public class DistributionMyShopVo {

    private Long shopId;

    private String shopName;

    private String shopLogo;

    /**
     * 推广员状态：1待审核 2已通过 3已拒绝 4已停用
     */
    private String promoterStatus;

    /**
     * 邀请码，仅已通过推广员返回
     */
    private String inviteCode;

    /**
     * 该店累计佣金
     */
    private BigDecimal totalCommission = BigDecimal.ZERO;

    /**
     * 该店可打款佣金
     */
    private BigDecimal availableCommission = BigDecimal.ZERO;
}
