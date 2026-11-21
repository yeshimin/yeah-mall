package com.yeshimin.yeahboot.data.domain.dto;

import com.yeshimin.yeahboot.common.common.validation.EnumValue;
import com.yeshimin.yeahboot.common.domain.base.BaseQueryDto;
import com.yeshimin.yeahboot.data.common.enums.ReviewRatingTypeEnum;
import com.yeshimin.yeahboot.data.common.enums.ReviewReplyStateEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * 评价查询条件
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ReviewQueryDto extends BaseQueryDto {

    /**
     * 关键词：商品名称、订单编号、评价用户昵称
     */
    private String keyword;

    /**
     * 商品SPU ID
     */
    private Long spuId;

    /**
     * 店铺ID
     */
    private Long shopId;

    /**
     * 是否仅查询有图评价
     */
    private Boolean hasImage;

    /**
     * 是否仅查询好评
     */
    private Boolean goodOnly;

    /**
     * 是否公开
     */
    private Boolean isVisible;

    /**
     * 评价等级：good好评、middle中评、bad差评
     */
    @EnumValue(enumClass = ReviewRatingTypeEnum.class, message = "评价等级不正确")
    private String ratingType;

    /**
     * 是否已回复
     */
    private Boolean isReplied;

    /**
     * 回复状态：pending待商家回复（无回复或最后一条为买家回复）、done待买家回复（最后一条为商家回复）
     */
    @EnumValue(enumClass = ReviewReplyStateEnum.class, message = "回复状态不正确")
    private String replyState;

    /**
     * 评价开始时间
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime beginTime;

    /**
     * 评价结束时间
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;
}
