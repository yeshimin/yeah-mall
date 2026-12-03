package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.common.domain.base.ConditionBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 会员法律文档同意记录
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_legal_consent")
public class LegalConsentEntity extends ConditionBaseEntity<LegalConsentEntity> {

    private Long memberId;
    private String docType;
    private Long docVersionId;
    private String versionNo;
    private String scope;
    private Long shopId;
    private String appTarget;
    private String terminal;
    private LocalDateTime agreedAt;
    private String ip;
    private String userAgent;
}