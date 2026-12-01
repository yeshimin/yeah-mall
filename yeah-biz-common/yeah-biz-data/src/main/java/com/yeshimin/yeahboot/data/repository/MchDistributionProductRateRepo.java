package com.yeshimin.yeahboot.data.repository;

import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionProductRateEntity;
import com.yeshimin.yeahboot.data.mapper.MchDistributionProductRateMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class MchDistributionProductRateRepo
        extends BaseRepo<MchDistributionProductRateMapper, MchDistributionProductRateEntity> {

    public MchDistributionProductRateEntity findByShopIdAndSpuId(Long shopId, Long spuId) {
        return lambdaQuery()
                .eq(MchDistributionProductRateEntity::getShopId, shopId)
                .eq(MchDistributionProductRateEntity::getSpuId, spuId)
                .one();
    }

    public List<MchDistributionProductRateEntity> listByShopId(Long shopId) {
        return lambdaQuery().eq(MchDistributionProductRateEntity::getShopId, shopId).list();
    }
}
