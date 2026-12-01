package com.yeshimin.yeahboot.data.repository;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.domain.entity.MemberGrowthLedgerEntity;
import com.yeshimin.yeahboot.data.mapper.MemberGrowthLedgerMapper;
import org.springframework.stereotype.Repository;

@Repository
public class MemberGrowthLedgerRepo extends BaseRepo<MemberGrowthLedgerMapper, MemberGrowthLedgerEntity> {

    public boolean existsByBiz(String bizType, Long bizId) {
        return this.lambdaQuery().eq(MemberGrowthLedgerEntity::getBizType, bizType)
                .eq(MemberGrowthLedgerEntity::getBizId, bizId).count() > 0;
    }

    public IPage<MemberGrowthLedgerEntity> pageByMemberId(Page<MemberGrowthLedgerEntity> page, Long memberId) {
        return this.lambdaQuery().eq(MemberGrowthLedgerEntity::getMemberId, memberId)
                .orderByDesc(MemberGrowthLedgerEntity::getId).page(page);
    }
}
