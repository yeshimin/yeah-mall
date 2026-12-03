package com.yeshimin.yeahboot.data.domain.dto;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class LegalDocumentSaveDto extends BaseDomain {

    private Long id;

    @NotBlank(message = "文档类型不能为空")
    private String docType;

    @NotBlank(message = "文档标题不能为空")
    @Size(max = 128, message = "文档标题过长")
    private String title;

    @NotBlank(message = "文档内容不能为空")
    private String content;

    @NotBlank(message = "版本号不能为空")
    @Size(max = 32, message = "版本号过长")
    private String versionNo;

    private LocalDateTime effectiveTime;
}