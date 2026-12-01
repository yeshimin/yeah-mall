package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.common.domain.base.ConditionBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 会员等级
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_member_level")
public class MemberLevelEntity extends ConditionBaseEntity<MemberLevelEntity> {

    private String name;

    private Long minGrowth;

    private Boolean isEnabled;

    private Integer sort;

    private String remark;
}
