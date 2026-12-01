package com.yeshimin.yeahboot.data.repository;

import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.domain.entity.MemberLevelEntity;
import com.yeshimin.yeahboot.data.mapper.MemberLevelMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MemberLevelRepo extends BaseRepo<MemberLevelMapper, MemberLevelEntity> {

    public List<MemberLevelEntity> findEnabledOrderByMinGrowthDesc() {
        return this.lambdaQuery().eq(MemberLevelEntity::getIsEnabled, true)
                .orderByDesc(MemberLevelEntity::getMinGrowth)
                .orderByAsc(MemberLevelEntity::getSort)
                .orderByDesc(MemberLevelEntity::getId).list();
    }

    public List<MemberLevelEntity> findEnabledOrderBySort() {
        return this.lambdaQuery().eq(MemberLevelEntity::getIsEnabled, true)
                .orderByAsc(MemberLevelEntity::getSort)
                .orderByAsc(MemberLevelEntity::getId).list();
    }
}
