package com.yeshimin.yeahboot.data.repository;

import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionConfigEntity;
import com.yeshimin.yeahboot.data.mapper.MchDistributionConfigMapper;
import org.springframework.stereotype.Repository;

@Repository
public class MchDistributionConfigRepo extends BaseRepo<MchDistributionConfigMapper, MchDistributionConfigEntity> {

    public MchDistributionConfigEntity findByShopId(Long shopId) {
        return lambdaQuery().eq(MchDistributionConfigEntity::getShopId, shopId).one();
    }
}
