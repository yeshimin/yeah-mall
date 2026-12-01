package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.data.domain.base.ShopConditionBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 店铺分销邀请关系
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_mch_distribution_relation")
public class MchDistributionRelationEntity extends ShopConditionBaseEntity<MchDistributionRelationEntity> {

    /**
     * 直接邀请人会员ID
     */
    private Long promoterMemberId;

    /**
     * 被邀请人会员ID
     */
    private Long inviteeMemberId;

    /**
     * 绑定来源：register 注册，login 登录
     */
    private String bindSource;

    /**
     * 绑定时间
     */
    private LocalDateTime bindTime;

    /**
     * 邀请人昵称（查询展示用）
     */
    @TableField(exist = false)
    private String promoterNickname;

    /**
     * 被邀请人昵称（查询展示用）
     */
    @TableField(exist = false)
    private String inviteeNickname;

    /**
     * 被邀请人头像（查询展示用）
     */
    @TableField(exist = false)
    private String inviteeAvatar;

    /**
     * 成交订单数（查询展示用）
     */
    @TableField(exist = false)
    private Long orderCount;

    /**
     * 成交金额（查询展示用）
     */
    @TableField(exist = false)
    private BigDecimal orderAmount;
}
