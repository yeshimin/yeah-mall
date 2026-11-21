package com.yeshimin.yeahboot.data.domain.vo;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商家评价统计视图
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ReviewStatsVo extends BaseDomain {

    /**
     * 全部评价数量
     */
    private Long total;

    /**
     * 好评数量（4-5 星）
     */
    private Long goodCount;

    /**
     * 中评数量（3 星）
     */
    private Long middleCount;

    /**
     * 差评数量（1-2 星）
     */
    private Long badCount;

    /**
     * 待商家回复数量（无回复或最后一条为买家回复）
     */
    private Long pendingCount;

    /**
     * 待买家回复数量（最后一条为商家回复）
     */
    private Long repliedCount;
}