package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.data.domain.base.ShopConditionBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 店铺分销打款批次
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_mch_distribution_payout")
public class MchDistributionPayoutEntity extends ShopConditionBaseEntity<MchDistributionPayoutEntity> {

    /**
     * 推广员会员ID
     */
    private Long promoterMemberId;

    /**
     * 打款批次编号
     */
    private String payoutNo;

    /**
     * 打款金额
     */
    private BigDecimal amount;

    /**
     * 佣金记录数
     */
    private Integer commissionCount;

    /**
     * 状态：1待打款，2已打款，3已取消
     */
    private String status;

    /**
     * 打款方式：offline 线下
     */
    private String payMethod;

    /**
     * 线下转账流水号
     */
    private String transactionNo;

    /**
     * 打款凭证文件Key
     */
    private String proof;

    /**
     * 打款时间
     */
    private LocalDateTime paidTime;

    /**
     * 备注
     */
    private String remark;

    /**
     * 推广员昵称（查询展示用）
     */
    @TableField(exist = false)
    private String promoterNickname;

    @TableField(exist = false)
    private String shopName;

    /**
     * 推广员头像（查询展示用）
     */
    @TableField(exist = false)
    private String promoterAvatar;
}
