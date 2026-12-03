package com.yeshimin.yeahboot.data.domain.dto;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
@EqualsAndHashCode(callSuper = true)
public class LegalConsentDto extends BaseDomain {

    @NotBlank(message = "文档类型不能为空")
    private String docType;

    @NotNull(message = "文档版本ID不能为空")
    private Long docVersionId;

    private String versionNo;
}