package com.yeshimin.yeahboot.merchant.domain.vo;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class SeckillActivityVo extends BaseDomain {

    /**
     * ID
     */
    private Long id;

    /**
     * 活动名称
     */
    private String name;

    /**
     * 活动描述
     */
    private String description;

    /**
     * 活动封面
     */
    private String coverImage;

    /**
     * 报名开始时间
     */
    private LocalDateTime applyBeginTime;

    /**
     * 报名截止时间
     */
    private LocalDateTime applyEndTime;

    /**
     * 活动开始时间
     */
    private LocalDateTime activityBeginTime;

    /**
     * 活动结束时间
     */
    private LocalDateTime activityEndTime;

    /**
     * 活动状态：见代码枚举 SeckillActivityStatusEnum
     */
    private String status;

    /**
     * 活动场次数量
     */
    private Long sessionCount;

    /**
     * 首个场次名称（按开始时间升序）
     */
    private String firstSessionName;

    /**
     * 当前商家报名总数
     */
    private Long applyCount;

    /**
     * 当前商家待审核报名数
     */
    private Long pendingCount;

    /**
     * 当前商家审核通过报名数
     */
    private Long passedCount;

    /**
     * 当前商家审核驳回报名数
     */
    private Long rejectedCount;
}
