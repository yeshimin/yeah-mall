package com.yeshimin.yeahboot.data.repository;

import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.domain.entity.LegalDocumentEntity;
import com.yeshimin.yeahboot.data.mapper.LegalDocumentMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Repository
public class LegalDocumentRepo extends BaseRepo<LegalDocumentMapper, LegalDocumentEntity> {

    public List<LegalDocumentEntity> listByType(String docType) {
        return lambdaQuery().eq(LegalDocumentEntity::getScope, "PLATFORM")
                .eq(LegalDocumentEntity::getDocType, docType)
                .orderByDesc(LegalDocumentEntity::getId)
                .list();
    }

    public LegalDocumentEntity findCurrent(String docType) {
        return lambdaQuery().eq(LegalDocumentEntity::getScope, "PLATFORM")
                .eq(LegalDocumentEntity::getDocType, docType)
                .eq(LegalDocumentEntity::getStatus, "PUBLISHED")
                .le(LegalDocumentEntity::getEffectiveTime, LocalDateTime.now())
                .orderByDesc(LegalDocumentEntity::getEffectiveTime)
                .orderByDesc(LegalDocumentEntity::getId)
                .last("LIMIT 1")
                .one();
    }
}