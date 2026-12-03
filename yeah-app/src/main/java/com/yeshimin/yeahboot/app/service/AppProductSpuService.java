package com.yeshimin.yeahboot.app.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.manticoresearch.client.model.HitsHits;
import com.manticoresearch.client.model.SearchResponse;
import com.yeshimin.yeahboot.app.common.enums.ProductSortEnum;
import com.yeshimin.yeahboot.app.domain.dto.HotProductSpuQueryDto;
import com.yeshimin.yeahboot.app.domain.dto.ProductSpuQueryDto;
import com.yeshimin.yeahboot.app.domain.vo.*;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.domain.dto.ProductSpuSearchQuery;
import com.yeshimin.yeahboot.data.domain.entity.*;
import com.yeshimin.yeahboot.data.domain.vo.ProductSpecOptVo;
import com.yeshimin.yeahboot.data.domain.vo.ProductSpecVo;
import com.yeshimin.yeahboot.data.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * App商品服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppProductSpuService {

    private static final int MAX_FULLTEXT_SCAN_PAGES = 100;

    private final ProductSpuRepo productSpuRepo;
    private final ProductSpuImageRepo productSpuImageRepo;
    private final ProductSpecDefRepo productSpecDefRepo;
    private final ProductSpecOptDefRepo productSpecOptDefRepo;
    private final ProductSpecRepo productSpecRepo;
    private final ProductSpecOptRepo productSpecOptRepo;
    private final ProductSkuRepo productSkuRepo;
    private final ProductSkuSpecRepo productSkuSpecRepo;
    private final ShopRepo shopRepo;
    private final ProductCategoryRepo productCategoryRepo;
    private final MallAppContextService mallAppContextService;

    private final AppFullTextSearchService fullTextSearchService;

    /**
     * 查询
     */
    public AppProductQueryVo query(ProductSpuQueryDto query) {
        this.validatePriceRange(query);
        Set<Long> visibleShopIds = mallAppContextService.queryVisibleShopIds();
        if (visibleShopIds.isEmpty()) {
            return this.emptyProductQueryVo();
        }
        ProductSortEnum sort = ProductSortEnum.of(query.getSortBy());
        if (mallAppContextService.isShopMode() || query.getCategoryId() != null
                || query.getMinPrice() != null || query.getMaxPrice() != null
                || sort == ProductSortEnum.SALES_ASC || sort == ProductSortEnum.SALES_DESC
                || StrUtil.isBlank(query.getKeyword())) {
            // 索引未保存分类、价格等筛选字段；这些条件以及实时销量排序直接查库，避免静默失效。
            return this.queryByDatabase(query, visibleShopIds);
        }
        try {
            return this.queryByFullText(query, visibleShopIds);
        } catch (RuntimeException exception) {
            // 全文检索不可用或扫描超过保护上限时降级查询业务库，保证商城基础浏览能力可用。
            log.warn("商品全文检索不可用，降级查询业务库", exception);
            return this.queryByDatabase(query, visibleShopIds);
        }
    }

    /**
     * 使用全文检索查询商品
     */
    private AppProductQueryVo queryByFullText(ProductSpuQueryDto query, Set<Long> visibleShopIds) {
        int pageSize = this.normalizePageSize(query.getPageSize(), 20);
        long current = this.parsePageToken(query.getScrollToken());
        ProductSortEnum sort = ProductSortEnum.of(query.getSortBy());
        List<ProductSpuEntity> visibleProducts = new ArrayList<>();
        Set<Long> scannedIds = new HashSet<>();
        String indexScrollToken = null;

        // 索引total未包含店铺和上架状态过滤，必须扫描候选并按业务库结果重新计数。
        for (int scanPage = 1; scanPage <= MAX_FULLTEXT_SCAN_PAGES; scanPage++) {
            SearchResponse response = fullTextSearchService.searchProduct(query.getKeyword(), sort,
                    indexScrollToken, pageSize);
            if (response == null || response.getHits() == null || response.getHits().getHits() == null
                    || Boolean.TRUE.equals(response.getTimedOut())) {
                throw new IllegalStateException("商品全文检索返回无效结果");
            }
            List<HitsHits> hits = response.getHits().getHits();
            if (hits.isEmpty()) {
                break;
            }
            List<Long> ids = hits.stream().map(HitsHits::getId).filter(Objects::nonNull)
                    .filter(scannedIds::add).collect(Collectors.toList());
            if (!ids.isEmpty()) {
                Map<Long, ProductSpuEntity> spuMap = productSpuRepo.findListByIds(ids).stream()
                        .collect(Collectors.toMap(ProductSpuEntity::getId, spu -> spu));
                for (Long id : ids) {
                    ProductSpuEntity spu = spuMap.get(id);
                    if (spu != null && Boolean.TRUE.equals(spu.getIsEnabled())
                            && visibleShopIds.contains(spu.getShopId())) {
                        visibleProducts.add(spu);
                    }
                }
            }
            indexScrollToken = response.getScroll();
            if (StrUtil.isBlank(indexScrollToken)) {
                break;
            }
            if (scanPage == MAX_FULLTEXT_SCAN_PAGES) {
                throw new IllegalStateException("商品全文检索候选超过保护上限");
            }
        }

        int total = visibleProducts.size();
        long offset = current - 1L > total / pageSize ? total : (current - 1L) * pageSize;
        int fromIndex = (int) Math.min(offset, total);
        int toIndex = (int) Math.min(offset + pageSize, total);
        List<ProductSpuEntity> pageProducts = visibleProducts.subList(fromIndex, toIndex);
        Map<Long, String> categoryNameMap = this.queryCategoryNameMap(pageProducts);
        Map<Long, Long> stockMap = this.querySpuStockMap(pageProducts);
        List<ProductVo> products = pageProducts.stream().map(spu -> {
            ProductVo vo = new ProductVo();
            vo.setId(spu.getId());
            vo.setCategoryId(spu.getCategoryId());
            vo.setCategoryName(categoryNameMap.get(spu.getCategoryId()));
            vo.setName(spu.getName());
            vo.setSubtitle(spu.getSubtitle());
            vo.setSales(spu.getSales());
            vo.setMinPrice(spu.getMinPrice());
            vo.setMaxPrice(spu.getMaxPrice());
            vo.setStock(stockMap.getOrDefault(spu.getId(), 0L));
            vo.setMainImage(spu.getMainImage());
            return vo;
        }).collect(Collectors.toList());

        boolean hasMore = offset + pageSize < total;
        AppProductQueryVo result = new AppProductQueryVo();
        result.setData(products);
        result.setTotal(total);
        result.setHasMore(hasMore);
        result.setScrollToken(hasMore ? String.valueOf(current + 1L) : null);
        return result;
    }

    /**
     * 使用业务库分页查询商品
     */
    private AppProductQueryVo queryByDatabase(ProductSpuQueryDto query, Set<Long> visibleShopIds) {
        int pageSize = this.normalizePageSize(query.getPageSize(), 20);
        long current = this.parsePageToken(query.getScrollToken());
        ProductSpuSearchQuery searchQuery = new ProductSpuSearchQuery();
        searchQuery.setKeyword(StrUtil.isNotBlank(query.getKeyword()) ? query.getKeyword() : null);
        searchQuery.setCategoryId(query.getCategoryId());
        searchQuery.setMinPrice(query.getMinPrice());
        searchQuery.setMaxPrice(query.getMaxPrice());
        searchQuery.setSortBy(query.getSortBy());

        Page<ProductSpuEntity> pageResult = productSpuRepo.findAppPage(new Page<>(current, pageSize),
                visibleShopIds, searchQuery);
        return this.toProductQueryVo(pageResult);
    }

    /**
     * 校验价格区间，避免反向条件命中错误商品。
     */
    private void validatePriceRange(ProductSpuQueryDto query) {
        BigDecimal minPrice = query.getMinPrice();
        BigDecimal maxPrice = query.getMaxPrice();
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new BaseException("最低价格不能高于最高价格");
        }
    }

    /**
     * 详情
     */
    public ProductDetailVo detail(Long id) {
        // 获取商品spu
        ProductSpuEntity entity = productSpuRepo.getOneById(id);
        mallAppContextService.checkShopVisible(entity.getShopId());
        if (!Boolean.TRUE.equals(entity.getIsEnabled())) {
            throw new BaseException("商品已下架");
        }

        // 商品图片
        List<ProductSpuImageEntity> listProductImage = productSpuImageRepo.findListBySpuId(entity.getId());
        List<String> banners =
                listProductImage.stream().map(ProductSpuImageEntity::getImageUrl).collect(Collectors.toList());

        // 查询规格信息
        List<ProductSpecVo> specs = this.querySpec(id);

        // 查询商品SKU信息
        List<ProductSkuVo> skus = productSkuRepo.findListBySpuId(id)
                .stream().map(e -> BeanUtil.copyProperties(e, ProductSkuVo.class)).collect(Collectors.toList());
        // get sku ids
        List<Long> skuIds = skus.stream().map(ProductSkuVo::getId).collect(Collectors.toList());

        // 查询SKU的规格信息
        Set<Long> skuOptIds = productSkuSpecRepo.findListBySkuIds(skuIds)
                .stream().map(ProductSkuSpecEntity::getOptId).collect(Collectors.toSet());

        // 店铺信息
        ShopEntity shop = shopRepo.getOneById(entity.getShopId());
        ShopVo shopVo = BeanUtil.copyProperties(shop, ShopVo.class);
        shopVo.setShopId(shop.getId());

        ProductDetailVo result = new ProductDetailVo();
        ProductVo productVo = BeanUtil.copyProperties(entity, ProductVo.class);
        if (!Boolean.TRUE.equals(shop.getVideoEnabled())) {
            productVo.setVideoFileKey(null);
            productVo.setVideoCoverFileKey(null);
        }
        result.setProduct(productVo);
        result.setBanners(banners);
        result.setSpecs(specs);
        result.setSkus(skus);
        result.setSkuOptIds(skuOptIds);
        result.setShop(shopVo);
        return result;
    }

    /**
     * 查询热门商品
     * 按照销量排序
     */
    public AppProductQueryVo queryHot(HotProductSpuQueryDto query) {
        int pageSize = this.normalizePageSize(query.getPageSize(), 10);
        long current = this.parsePageToken(query.getScrollToken());
        Set<Long> visibleShopIds = mallAppContextService.queryVisibleShopIds();
        if (visibleShopIds.isEmpty()) {
            return this.emptyProductQueryVo();
        }

        LambdaQueryWrapper<ProductSpuEntity> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(ProductSpuEntity::getIsEnabled, true);
        wrapper.in(ProductSpuEntity::getShopId, visibleShopIds);
        wrapper.orderByDesc(ProductSpuEntity::getSales)
                .orderByAsc(ProductSpuEntity::getId);
        IPage<ProductSpuEntity> pageResult = productSpuRepo.page(new Page<>(current, pageSize), wrapper);

        return this.toProductQueryVo(pageResult);
    }

    /**
     * 将商品分页结果转换为App查询结果
     */
    private AppProductQueryVo toProductQueryVo(IPage<ProductSpuEntity> pageResult) {
        Map<Long, String> categoryNameMap = this.queryCategoryNameMap(pageResult.getRecords());
        Map<Long, Long> stockMap = this.querySpuStockMap(pageResult.getRecords());
        List<ProductVo> products = pageResult.getRecords().stream()
                .map(entity -> {
                    ProductVo product = BeanUtil.copyProperties(entity, ProductVo.class);
                    product.setCategoryName(categoryNameMap.get(entity.getCategoryId()));
                    product.setStock(stockMap.getOrDefault(entity.getId(), 0L));
                    return product;
                })
                .collect(Collectors.toList());
        boolean hasMore = (pageResult.getCurrent() - 1) * pageResult.getSize()
                + pageResult.getRecords().size() < pageResult.getTotal();

        AppProductQueryVo result = new AppProductQueryVo();
        result.setData(products);
        result.setTotal((int) Math.min(pageResult.getTotal(), Integer.MAX_VALUE));
        result.setHasMore(hasMore);
        result.setScrollToken(hasMore ? String.valueOf(pageResult.getCurrent() + 1) : null);
        return result;
    }

    /**
     * 创建空商品查询结果
     */
    private AppProductQueryVo emptyProductQueryVo() {
        AppProductQueryVo result = new AppProductQueryVo();
        result.setData(Collections.emptyList());
        result.setTotal(0);
        result.setHasMore(false);
        return result;
    }

    /**
     * 批量查询商品分类名称
     */
    private Map<Long, String> queryCategoryNameMap(Collection<ProductSpuEntity> products) {
        Set<Long> categoryIds = products.stream()
                .map(ProductSpuEntity::getCategoryId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (categoryIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return productCategoryRepo.findListByIds(categoryIds).stream()
                .collect(Collectors.toMap(ProductCategoryEntity::getId, ProductCategoryEntity::getName));
    }

    /**
     * 批量汇总SPU可售库存，用于列表售罄状态。
     */
    private Map<Long, Long> querySpuStockMap(Collection<ProductSpuEntity> products) {
        Set<Long> spuIds = products.stream()
                .map(ProductSpuEntity::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (spuIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return productSkuRepo.findStockListBySpuIds(spuIds).stream()
                .collect(Collectors.groupingBy(ProductSkuEntity::getSpuId,
                        Collectors.summingLong(sku -> sku.getStock() == null ? 0L : sku.getStock())));
    }

    /**
     * 解析数据库查询分页标识
     */
    private long parsePageToken(String scrollToken) {
        if (StrUtil.isBlank(scrollToken)) {
            return 1L;
        }
        try {
            return Math.max(Long.parseLong(scrollToken), 1L);
        } catch (NumberFormatException ignored) {
            log.warn("商品分页标识无效，使用第一页");
            return 1L;
        }
    }

    /**
     * 规范分页大小
     */
    private int normalizePageSize(Integer pageSize, int defaultSize) {
        return pageSize == null ? defaultSize : Math.min(Math.max(pageSize, 1), 50);
    }

    // ================================================================================

    /**
     * 查询商品spu规格
     */
    private List<ProductSpecVo> querySpec(Long spuId) {
        // 查询规格
        List<ProductSpecEntity> listProductSpec = productSpecRepo.findListBySpuId(spuId);
        Map<Long, Integer> mapSpecSort = listProductSpec.stream()
                .collect(Collectors.toMap(ProductSpecEntity::getSpecId, ProductSpecEntity::getSort));
        List<Long> specIds = listProductSpec.stream().map(ProductSpecEntity::getSpecId).collect(Collectors.toList());
        List<ProductSpecDefEntity> listSpec = productSpecDefRepo.findListByIds(specIds);
        // 查询选项
        List<ProductSpecOptEntity> listProductSpecOpt = productSpecOptRepo.findListBySpuId(spuId);
        Map<Long, Integer> mapOptSort = listProductSpecOpt.stream()
                .collect(Collectors.toMap(ProductSpecOptEntity::getOptId, ProductSpecOptEntity::getSort));
        List<Long> optIds = listProductSpecOpt.stream()
                .map(ProductSpecOptEntity::getOptId).collect(Collectors.toList());
        List<ProductSpecOptDefEntity> listOpt = productSpecOptDefRepo.findListByIds(optIds);
        Map<Long, List<ProductSpecOptDefEntity>> mapListOpt =
                listOpt.stream().collect(Collectors.groupingBy(ProductSpecOptDefEntity::getSpecId));

        return listSpec.stream().map(spec -> {
            // 规格
            ProductSpecVo specVo = new ProductSpecVo();
            specVo.setSpecId(spec.getId());
            specVo.setSpecName(spec.getSpecName());
            specVo.setSort(mapSpecSort.get(spec.getId()));

            // 选项
            List<ProductSpecOptVo> listOptVo = mapListOpt.getOrDefault(spec.getId(), new ArrayList<>())
                    .stream().map(opt -> {
                        ProductSpecOptVo optVo = new ProductSpecOptVo();
                        optVo.setSpecId(spec.getId());
                        optVo.setSpecName(spec.getSpecName());
                        optVo.setOptId(opt.getId());
                        optVo.setOptName(opt.getOptName());
                        optVo.setSort(mapOptSort.get(opt.getId()));
                        return optVo;
                    }).sorted(Comparator.comparing(ProductSpecOptVo::getSort)).collect(Collectors.toList());
            specVo.setOpts(listOptVo);

            return specVo;
        }).sorted(Comparator.comparing(ProductSpecVo::getSort)).collect(Collectors.toList());
    }
}
