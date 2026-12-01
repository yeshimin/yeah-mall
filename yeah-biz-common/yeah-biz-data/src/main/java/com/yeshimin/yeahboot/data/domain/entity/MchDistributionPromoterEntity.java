package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.data.domain.base.ShopConditionBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 店铺分销推广员
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_mch_distribution_promoter")
public class MchDistributionPromoterEntity extends ShopConditionBaseEntity<MchDistributionPromoterEntity> {

    /**
     * 会员ID
     */
    private Long memberId;

    /**
     * 全局唯一邀请码
     */
    private String inviteCode;

    /**
     * 状态：1待审核，2已通过，3已拒绝，4已停用
     */
    private String status;

    /**
     * 申请备注
     */
    private String applyRemark;

    /**
     * 审核备注
     */
    private String auditRemark;

    /**
     * 审核时间
     */
    private LocalDateTime auditTime;

    /**
     * 审核人
     */
    private String auditBy;

    /**
     * 会员昵称（查询展示用）
     */
    @TableField(exist = false)
    private String memberNickname;

    /**
     * 会员头像（查询展示用）
     */
    @TableField(exist = false)
    private String memberAvatar;

    /**
     * 会员账号（查询展示用）
     */
    @TableField(exist = false)
    private String memberAccount;

    /**
     * 邀请人数（查询展示用）
     */
    @TableField(exist = false)
    private Long inviteeCount;

    /**
     * 成交金额（查询展示用）
     */
    @TableField(exist = false)
    private java.math.BigDecimal orderAmount;
}
