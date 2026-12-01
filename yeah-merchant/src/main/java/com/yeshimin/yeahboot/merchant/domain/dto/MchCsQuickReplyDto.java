package com.yeshimin.yeahboot.merchant.domain.dto;

import lombok.Data;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 商家客服快捷回复保存/更新请求
 */
@Data
public class MchCsQuickReplyDto {

    /**
     * 更新时必填，新增时为空
     */
    private Long id;

    /**
     * 新增必填；更新时如果填写必须与原有店铺一致
     */
    private Long shopId;

    @NotBlank(message = "快捷回复内容不能为空")
    @Size(max = 500, message = "快捷回复内容不能超过500个字符")
    private String content;

    @Min(value = 0, message = "排序不能小于0")
    private Integer sort;

    @NotNull(message = "状态不能为空")
    @Min(value = 0, message = "状态只能为0或1")
    @Max(value = 1, message = "状态只能为0或1")
    private Integer status;
}
