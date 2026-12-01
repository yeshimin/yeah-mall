package com.yeshimin.yeahboot.data.domain.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * App 分销团队成员
 */
@Data
public class DistributionTeamMemberVo {

    /**
     * 会员ID
     */
    private Long memberId;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像
     */
    private String avatar;

    /**
     * 层级：1一级，2二级
     */
    private Integer level;

    /**
     * 绑定时间
     */
    private LocalDateTime bindTime;

    /**
     * 成交订单数
     */
    private Long orderCount = 0L;

    /**
     * 成交金额
     */
    private BigDecimal orderAmount = BigDecimal.ZERO;
}
