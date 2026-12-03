package com.yeshimin.yeahboot.merchant.domain.dto;

import com.yeshimin.yeahboot.common.controller.validation.Update;
import com.yeshimin.yeahboot.merchant.domain.base.ShopDataBaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 商品spu更新DTO。
 * 业务字段传 null 表示保留原值；非 null 表示更新，空字符串和空列表也会按明确更新处理。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ProductSpuUpdateDto extends ShopDataBaseDomain {

    /**
     * 主键ID
     */
    @NotNull(message = "主键ID不能为空", groups = {Update.class})
    private Long id;

    /**
     * 商品分类ID
     */
    private Long categoryId;

    /**
     * 商品名称
     */
    private String name;

    /**
     * 商品副标题
     */
    private String subtitle;

    /**
     * 商品规格与选项
     */
    @Valid
    private List<SpecOptDto> specs;

    /**
     * 详细描述
     */
    private String detailDesc;

    /**
     * 详情描述富文本中的图片集合
     */
    private List<String> detailImages;

    /**
     * 商品视频文件key；空字符串表示移除视频
     */
    private String videoFileKey;

    /**
     * 商品视频封面文件key；空字符串表示移除封面
     */
    private String videoCoverFileKey;

    /**
     * 运费模板ID；null 保留原值，0 表示清空并继承店铺默认模板
     */
    private Long freightTemplateId;
}
