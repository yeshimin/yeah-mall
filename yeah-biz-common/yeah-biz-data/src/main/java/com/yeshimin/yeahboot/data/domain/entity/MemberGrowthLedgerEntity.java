package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.common.domain.base.ConditionBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 会员成长值流水
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_member_growth_ledger")
public class MemberGrowthLedgerEntity extends ConditionBaseEntity<MemberGrowthLedgerEntity> {

    private Long memberId;

    private Long changeGrowth;

    private Long balanceBefore;

    private Long balanceAfter;

    private String bizType;

    private Long bizId;

    private String bizNo;

    private String description;
}
