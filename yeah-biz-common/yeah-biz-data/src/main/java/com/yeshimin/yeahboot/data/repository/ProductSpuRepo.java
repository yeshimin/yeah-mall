package com.yeshimin.yeahboot.data.repository;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.domain.dto.ProductSpuSearchQuery;
import com.yeshimin.yeahboot.data.domain.entity.ProductSkuEntity;
import com.yeshimin.yeahboot.data.domain.entity.ProductSpuEntity;
import com.yeshimin.yeahboot.data.domain.vo.ShopProductCountVo;
import com.yeshimin.yeahboot.data.mapper.ProductSpuMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Repository
public class ProductSpuRepo extends BaseRepo<ProductSpuMapper, ProductSpuEntity> {

    /**
     * 按店铺统计商品数量
     */
    public Map<Long, Long> countByShopIds(Collection<Long> shopIds) {
        if (shopIds == null || shopIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return baseMapper.selectCountByShopIds(shopIds).stream()
                .collect(Collectors.toMap(ShopProductCountVo::getShopId, ShopProductCountVo::getProductCount));
    }

    /**
     * App商品搜索分页
     */
    public Page<ProductSpuEntity> findAppPage(Page<ProductSpuEntity> page, Collection<Long> shopIds,
                                              ProductSpuSearchQuery query) {
        return baseMapper.selectAppProductPage(page, shopIds, query);
    }

    /**
     * countByShopIdAndName
     */
    public long countByShopIdAndName(Long shopId, String name) {
        return lambdaQuery().eq(ProductSpuEntity::getShopId, shopId).eq(ProductSpuEntity::getName, name).count();
    }

    /**
     * 按名称模糊查询店铺商品ID集合
     */
    public List<Long> findIdListByShopIdAndNameLike(Long shopId, String name) {
        if (shopId == null || name == null || name.isEmpty()) {
            return Collections.emptyList();
        }
        return lambdaQuery().select(ProductSpuEntity::getId)
                .eq(ProductSpuEntity::getShopId, shopId)
                .like(ProductSpuEntity::getName, name)
                .list().stream().map(ProductSpuEntity::getId).collect(Collectors.toList());
    }

    /**
     * 统计ids中不属于mchId的数据
     */
    public long countByIdsAndNotMchId(Long mchId, Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("ids不能为空");
        }
        return lambdaQuery().in(ProductSpuEntity::getId, ids).ne(ProductSpuEntity::getMchId, mchId).count();
    }

    /**
     * countByIdAndShopId
     */
    public long countByIdAndShopId(Long id, Long shopId) {
        return lambdaQuery().eq(ProductSpuEntity::getId, id).eq(ProductSpuEntity::getShopId, shopId).count();
    }

    /**
     * findOneByIdAndShopId
     */
    public ProductSpuEntity findOneByIdAndShopId(Long id, Long shopId) {
        return lambdaQuery().eq(ProductSpuEntity::getId, id).eq(ProductSpuEntity::getShopId, shopId).one();
    }

    /**
     * countByShopId
     */
    public long countByShopId(Long shopId) {
        if (shopId == null) {
            throw new IllegalArgumentException("shopId不能为空");
        }
        return lambdaQuery().eq(ProductSpuEntity::getShopId, shopId).count();
    }

    /**
     * 统计店铺在售商品数量
     */
    public long countEnabledByShopId(Long shopId) {
        if (shopId == null) {
            throw new IllegalArgumentException("shopId不能为空");
        }
        return lambdaQuery().eq(ProductSpuEntity::getShopId, shopId)
                .eq(ProductSpuEntity::getIsEnabled, true).count();
    }

    /**
     * 原子增加商品累计支付件数
     */
    public boolean increaseSales(Long id, Integer quantity) {
        if (id == null || quantity == null || quantity <= 0) {
            throw new IllegalArgumentException("商品ID不能为空且销量增量必须大于0");
        }
        return baseMapper.increaseSales(id, quantity) == 1;
    }

    /**
     * countByCategoryId
     */
    public long countByCategoryId(Long categoryId) {
        if (categoryId == null) {
            throw new IllegalArgumentException("categoryId不能为空");
        }
        return lambdaQuery().eq(ProductSpuEntity::getCategoryId, categoryId).count();
    }

    /**
     * updateMinAndMaxPrice
     */
    public ProductSpuEntity updateMinAndMaxPrice(ProductSpuEntity spu, List<ProductSkuEntity> listSku, boolean dump) {
        boolean changed = false;

        // 获取最小值和最大值
        BigDecimal minPrice = null;
        BigDecimal maxPrice = null;
        for (ProductSkuEntity sku : listSku) {
            if (minPrice == null || sku.getPrice().compareTo(minPrice) < 0) {
                minPrice = sku.getPrice();
            }
            if (maxPrice == null || sku.getPrice().compareTo(maxPrice) > 0) {
                maxPrice = sku.getPrice();
            }
        }

        if (minPrice == null) {
            minPrice = BigDecimal.ZERO;
        }
        if (maxPrice == null) {
            maxPrice = BigDecimal.ZERO;
        }

        if (minPrice.compareTo(spu.getMinPrice()) != 0 || maxPrice.compareTo(spu.getMaxPrice()) != 0) {
            if (dump) {
                spu.setMinPrice(minPrice);
                spu.setMaxPrice(maxPrice);
                spu.updateById();
            }
        }

        return spu;
    }
}
