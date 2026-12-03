package com.yeshimin.yeahboot.merchant.domain.dto;

import com.yeshimin.yeahboot.common.controller.validation.Create;
import com.yeshimin.yeahboot.merchant.domain.base.ShopDataBaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.Valid;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;
import java.util.List;

/**
 * 商品spu创建DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ProductSpuCreateDto extends ShopDataBaseDomain {

    /**
     * 商品分类ID
     */
    @NotNull(message = "商品分类ID不能为空", groups = {Create.class})
    private Long categoryId;

    /**
     * 商品名称
     */
    @NotBlank(message = "商品名称不能为空", groups = {Create.class})
    private String name;

    /**
     * 商品副标题
     */
    @Size(max = 128, message = "商品副标题不能超过128个字符")
    private String subtitle;

    /**
     * 商品规格与选项
     */
    @Valid
//    @NotEmpty(message = "商品规格与选项不能为空", groups = {Create.class})
    private List<SpecOptDto> specs;

    /**
     * 详细描述
     */
//    @NotNull(message = "商品详细描述不能为空", groups = {Create.class})
    private String detailDesc;

    /**
     * 详情描述富文本中的图片集合
     */
    private List<String> detailImages;

    /**
     * 商品视频文件key
     */
    private String videoFileKey;

    /**
     * 商品视频封面文件key
     */
    private String videoCoverFileKey;

    /**
     * 运费模板ID；为空时继承店铺默认模板
     */
    private Long freightTemplateId;
}
