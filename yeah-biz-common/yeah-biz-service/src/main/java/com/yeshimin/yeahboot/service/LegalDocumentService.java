package com.yeshimin.yeahboot.service;

import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.common.enums.LegalDocStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.LegalDocTypeEnum;
import com.yeshimin.yeahboot.data.domain.dto.LegalConsentDto;
import com.yeshimin.yeahboot.data.domain.dto.LegalDocumentSaveDto;
import com.yeshimin.yeahboot.data.domain.entity.LegalConsentEntity;
import com.yeshimin.yeahboot.data.domain.entity.LegalDocumentEntity;
import com.yeshimin.yeahboot.data.repository.LegalConsentRepo;
import com.yeshimin.yeahboot.data.repository.LegalDocumentRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LegalDocumentService {

    private final LegalDocumentRepo documentRepo;
    private final LegalConsentRepo consentRepo;

    public List<LegalDocumentEntity> list(String docType) {
        return documentRepo.listByType(docType);
    }

    public LegalDocumentEntity detail(Long id) {
        return documentRepo.getOneById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public LegalDocumentEntity create(LegalDocumentSaveDto dto) {
        this.checkDocType(dto.getDocType());
        LegalDocumentEntity entity = new LegalDocumentEntity();
        entity.setDocType(dto.getDocType());
        entity.setScope("PLATFORM");
        entity.setShopId(0L);
        entity.setTitle(dto.getTitle().trim());
        entity.setContent(dto.getContent());
        entity.setVersionNo(dto.getVersionNo().trim());
        entity.setStatus(LegalDocStatusEnum.DRAFT.getValue());
        entity.setEffectiveTime(dto.getEffectiveTime());
        entity.insert();
        return entity;
    }

    @Transactional(rollbackFor = Exception.class)
    public LegalDocumentEntity update(LegalDocumentSaveDto dto) {
        if (dto.getId() == null) {
            throw new BaseException("文档ID不能为空");
        }
        this.checkDocType(dto.getDocType());
        LegalDocumentEntity entity = documentRepo.getOneById(dto.getId());
        if (entity == null) {
            throw new BaseException("文档不存在");
        }
        if (LegalDocStatusEnum.PUBLISHED.getValue().equals(entity.getStatus())) {
            throw new BaseException("已发布文档不能直接修改，请新增版本");
        }
        entity.setDocType(dto.getDocType());
        entity.setTitle(dto.getTitle().trim());
        entity.setContent(dto.getContent());
        entity.setVersionNo(dto.getVersionNo().trim());
        entity.setEffectiveTime(dto.getEffectiveTime());
        entity.updateById();
        return entity;
    }

    @Transactional(rollbackFor = Exception.class)
    public void publish(Long id) {
        LegalDocumentEntity entity = this.requireDocument(id);
        if (LegalDocStatusEnum.PUBLISHED.getValue().equals(entity.getStatus())) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        entity.setStatus(LegalDocStatusEnum.PUBLISHED.getValue());
        entity.setPublishedTime(now);
        if (entity.getEffectiveTime() == null) {
            entity.setEffectiveTime(now);
        }
        entity.updateById();
    }

    @Transactional(rollbackFor = Exception.class)
    public void offline(Long id) {
        LegalDocumentEntity entity = this.requireDocument(id);
        entity.setStatus(LegalDocStatusEnum.OFFLINE.getValue());
        entity.updateById();
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        LegalDocumentEntity entity = this.requireDocument(id);
        if (LegalDocStatusEnum.PUBLISHED.getValue().equals(entity.getStatus())) {
            throw new BaseException("已发布文档不能删除，请先下线");
        }
        documentRepo.removeById(id);
    }

    public LegalDocumentEntity current(String docType) {
        return documentRepo.findCurrent(docType);
    }

    @Transactional(rollbackFor = Exception.class)
    public void recordConsent(Long memberId, LegalConsentDto dto, String appTarget, String terminal,
                              String ip, String userAgent) {
        LegalDocumentEntity document = this.requireDocument(dto.getDocVersionId());
        if (!LegalDocStatusEnum.PUBLISHED.getValue().equals(document.getStatus())) {
            throw new BaseException("文档版本未发布");
        }
        if (consentRepo.findOne(memberId, document.getId()) != null) {
            return;
        }
        LegalConsentEntity consent = new LegalConsentEntity();
        consent.setMemberId(memberId);
        consent.setDocType(document.getDocType());
        consent.setDocVersionId(document.getId());
        consent.setVersionNo(document.getVersionNo());
        consent.setScope(document.getScope());
        consent.setShopId(document.getShopId());
        consent.setAppTarget(appTarget);
        consent.setTerminal(terminal);
        consent.setAgreedAt(LocalDateTime.now());
        consent.setIp(ip);
        consent.setUserAgent(userAgent);
        consent.insert();
    }

    private LegalDocumentEntity requireDocument(Long id) {
        LegalDocumentEntity entity = id == null ? null : documentRepo.getOneById(id);
        if (entity == null) {
            throw new BaseException("文档不存在");
        }
        return entity;
    }

    private void checkDocType(String docType) {
        if (LegalDocTypeEnum.of(docType) == null) {
            throw new BaseException("文档类型不正确");
        }
    }
}