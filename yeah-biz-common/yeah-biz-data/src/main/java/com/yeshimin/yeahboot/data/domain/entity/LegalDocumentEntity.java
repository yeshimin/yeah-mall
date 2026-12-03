package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.common.domain.base.ConditionBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 法律文档版本
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_legal_document")
public class LegalDocumentEntity extends ConditionBaseEntity<LegalDocumentEntity> {

    /**
     * 文档类型：SERVICE_AGREEMENT/PRIVACY_POLICY/ABOUT
     */
    private String docType;

    /**
     * 作用域：PLATFORM/SHOP
     */
    private String scope;

    /**
     * 店铺ID；平台文档为0
     */
    private Long shopId;

    private String title;

    /**
     * 富文本正文
     */
    private String content;

    private String versionNo;

    /**
     * DRAFT/PUBLISHED/OFFLINE
     */
    private String status;

    private LocalDateTime effectiveTime;

    private LocalDateTime publishedTime;
}