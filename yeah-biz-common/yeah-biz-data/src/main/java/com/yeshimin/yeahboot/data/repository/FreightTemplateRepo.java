package com.yeshimin.yeahboot.data.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.domain.entity.FreightTemplateEntity;
import com.yeshimin.yeahboot.data.mapper.FreightTemplateMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;

@Slf4j
@Repository
public class FreightTemplateRepo extends BaseRepo<FreightTemplateMapper, FreightTemplateEntity> {

    public List<FreightTemplateEntity> findListByShopId(Long shopId) {
        return lambdaQuery().eq(FreightTemplateEntity::getShopId, shopId)
                .orderByDesc(FreightTemplateEntity::getIsDefault)
                .orderByAsc(FreightTemplateEntity::getId)
                .list();
    }

    public FreightTemplateEntity findDefaultByShopId(Long shopId) {
        LambdaQueryWrapper<FreightTemplateEntity> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(FreightTemplateEntity::getShopId, shopId)
                .eq(FreightTemplateEntity::getIsDefault, true)
                .eq(FreightTemplateEntity::getIsEnabled, true)
                .orderByDesc(FreightTemplateEntity::getId)
                .last("LIMIT 1");
        return super.getOne(wrapper);
    }

    public FreightTemplateEntity findEnabledByIdAndShopId(Long id, Long shopId) {
        LambdaQueryWrapper<FreightTemplateEntity> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(FreightTemplateEntity::getId, id)
                .eq(FreightTemplateEntity::getShopId, shopId)
                .eq(FreightTemplateEntity::getIsEnabled, true)
                .last("LIMIT 1");
        return super.getOne(wrapper);
    }
}