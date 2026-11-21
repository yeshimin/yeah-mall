package com.yeshimin.yeahboot.merchant.domain.dto;

import com.yeshimin.yeahboot.merchant.domain.base.ShopDataBaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

@Data
@EqualsAndHashCode(callSuper = true)
public class ProductSpuMainImageSetDto extends ShopDataBaseDomain {

    /**
     * 主图fileKey：先经通用上传接口取得临时key（isUsed=false），确认保存时再更新并markUse。
     */
    @NotBlank(message = "主图不能为空")
    private String mainImage;

    @NotNull(message = "商品SPU ID不能为空")
    private Long spuId;
}