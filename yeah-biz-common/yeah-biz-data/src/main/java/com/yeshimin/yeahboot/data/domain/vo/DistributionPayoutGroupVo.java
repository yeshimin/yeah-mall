package com.yeshimin.yeahboot.data.domain.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 商家可打款佣金分组
 */
@Data
public class DistributionPayoutGroupVo {

    private Long promoterMemberId;

    private String promoterNickname;

    private String promoterAvatar;

    private BigDecimal amount = BigDecimal.ZERO;

    private Long commissionCount = 0L;
}
