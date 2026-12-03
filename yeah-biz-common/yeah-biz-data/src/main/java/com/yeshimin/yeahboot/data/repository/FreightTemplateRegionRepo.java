package com.yeshimin.yeahboot.data.repository;

import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.domain.entity.FreightTemplateRegionEntity;
import com.yeshimin.yeahboot.data.mapper.FreightTemplateRegionMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

@Slf4j
@Repository
public class FreightTemplateRegionRepo extends BaseRepo<FreightTemplateRegionMapper, FreightTemplateRegionEntity> {

    public List<FreightTemplateRegionEntity> findListByTemplateId(Long templateId) {
        return lambdaQuery().eq(FreightTemplateRegionEntity::getTemplateId, templateId)
                .orderByAsc(FreightTemplateRegionEntity::getProvinceCode)
                .list();
    }

    public List<FreightTemplateRegionEntity> findListByTemplateIds(Collection<Long> templateIds) {
        if (templateIds == null || templateIds.isEmpty()) {
            return Collections.emptyList();
        }
        return lambdaQuery().in(FreightTemplateRegionEntity::getTemplateId, templateIds).list();
    }

    public void deleteByTemplateId(Long templateId) {
        lambdaUpdate().eq(FreightTemplateRegionEntity::getTemplateId, templateId).remove();
    }
}