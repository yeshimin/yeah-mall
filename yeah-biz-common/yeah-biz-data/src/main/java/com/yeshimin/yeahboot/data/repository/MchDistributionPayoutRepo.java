package com.yeshimin.yeahboot.data.repository;

import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPayoutEntity;
import com.yeshimin.yeahboot.data.mapper.MchDistributionPayoutMapper;
import org.springframework.stereotype.Repository;

@Repository
public class MchDistributionPayoutRepo extends BaseRepo<MchDistributionPayoutMapper, MchDistributionPayoutEntity> {

    public MchDistributionPayoutEntity findByPayoutNo(String payoutNo) {
        return lambdaQuery().eq(MchDistributionPayoutEntity::getPayoutNo, payoutNo).one();
    }

    public MchDistributionPayoutEntity findOneByIdForUpdate(Long id) {
        return lambdaQuery()
                .eq(MchDistributionPayoutEntity::getId, id)
                .last("FOR UPDATE")
                .one();
    }
}
