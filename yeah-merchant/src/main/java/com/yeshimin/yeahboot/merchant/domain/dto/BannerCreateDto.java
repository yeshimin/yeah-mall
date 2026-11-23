package com.yeshimin.yeahboot.merchant.domain.dto;

import com.yeshimin.yeahboot.merchant.domain.base.ShopDataBaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Data
@EqualsAndHashCode(callSuper = true)
public class BannerCreateDto extends ShopDataBaseDomain {

    @NotNull(message = "文件不能为空")
    private MultipartFile file;

    /**
     * 轮播标题
     */
    @NotBlank(message = "轮播标题不能为空")
    @Size(max = 64, message = "轮播标题不能超过64个字符")
    private String title;

    /**
     * 跳转目标，为空时不跳转
     */
    @Pattern(regexp = "^$|^/pages/.*", message = "跳转目标必须是/pages/开头的站内路径")
    private String target;

    /**
     * 排序：大于等于1，越小越靠前
     */
    @Min(value = 1, message = "排序必须大于等于1")
    private Integer sort;

    /**
     * 是否启用
     */
    private Boolean isEnabled;
}
