package com.yeshimin.yeahboot.data.repository;

import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.domain.entity.LegalConsentEntity;
import com.yeshimin.yeahboot.data.mapper.LegalConsentMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

@Slf4j
@Repository
public class LegalConsentRepo extends BaseRepo<LegalConsentMapper, LegalConsentEntity> {

    public LegalConsentEntity findOne(Long memberId, Long docVersionId) {
        return lambdaQuery().eq(LegalConsentEntity::getMemberId, memberId)
                .eq(LegalConsentEntity::getDocVersionId, docVersionId)
                .last("LIMIT 1")
                .one();
    }
}