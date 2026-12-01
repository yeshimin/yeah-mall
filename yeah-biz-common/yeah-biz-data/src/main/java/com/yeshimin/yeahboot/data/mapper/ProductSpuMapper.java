package com.yeshimin.yeahboot.data.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.data.domain.dto.ProductSpuSearchQuery;
import com.yeshimin.yeahboot.data.domain.entity.ProductSpuEntity;
import com.yeshimin.yeahboot.data.domain.vo.ShopProductCountVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

@Mapper
public interface ProductSpuMapper extends BaseMapper<ProductSpuEntity> {

    /**
     * 按店铺统计商品数量
     */
    List<ShopProductCountVo> selectCountByShopIds(@Param("shopIds") Collection<Long> shopIds);

    /**
     * 原子增加商品累计支付件数
     */
    int increaseSales(@Param("id") Long id, @Param("quantity") Integer quantity);

    /**
     * App商品搜索分页，关键词同时匹配SPU和SKU名称及规格选项。
     */
    Page<ProductSpuEntity> selectAppProductPage(Page<ProductSpuEntity> page,
                                                @Param("shopIds") Collection<Long> shopIds,
                                                @Param("query") ProductSpuSearchQuery query);
}
