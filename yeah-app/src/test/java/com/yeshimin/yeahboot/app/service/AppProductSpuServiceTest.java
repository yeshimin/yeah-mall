package com.yeshimin.yeahboot.app.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.manticoresearch.client.model.HitsHits;
import com.manticoresearch.client.model.SearchResponse;
import com.manticoresearch.client.model.SearchResponseHits;
import com.yeshimin.yeahboot.app.common.enums.ProductSortEnum;
import com.yeshimin.yeahboot.app.domain.dto.ProductSpuQueryDto;
import com.yeshimin.yeahboot.app.domain.vo.AppProductQueryVo;
import com.yeshimin.yeahboot.app.domain.vo.ProductDetailVo;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.domain.dto.ProductSpuSearchQuery;
import com.yeshimin.yeahboot.data.domain.entity.ProductSpuEntity;
import com.yeshimin.yeahboot.data.domain.entity.ShopEntity;
import com.yeshimin.yeahboot.data.repository.ProductCategoryRepo;
import com.yeshimin.yeahboot.data.repository.ProductSkuRepo;
import com.yeshimin.yeahboot.data.repository.ProductSkuSpecRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpecDefRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpecOptDefRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpecOptRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpecRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpuImageRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpuRepo;
import com.yeshimin.yeahboot.data.repository.ShopRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppProductSpuServiceTest {

    @Mock
    private ProductSpuRepo productSpuRepo;
    @Mock
    private ProductSpuImageRepo productSpuImageRepo;
    @Mock
    private ProductSpecDefRepo productSpecDefRepo;
    @Mock
    private ProductSpecOptDefRepo productSpecOptDefRepo;
    @Mock
    private ProductSpecRepo productSpecRepo;
    @Mock
    private ProductSpecOptRepo productSpecOptRepo;
    @Mock
    private ProductSkuRepo productSkuRepo;
    @Mock
    private ProductSkuSpecRepo productSkuSpecRepo;
    @Mock
    private ShopRepo shopRepo;
    @Mock
    private ProductCategoryRepo productCategoryRepo;
    @Mock
    private MallAppContextService mallAppContextService;
    @Mock
    private AppFullTextSearchService fullTextSearchService;
    @InjectMocks
    private AppProductSpuService service;

    @Test
    void indexFailureFallsBackToSql() {
        ProductSpuQueryDto query = this.query("shoe", "1", null, 20);
        when(mallAppContextService.queryVisibleShopIds()).thenReturn(Collections.singleton(1L));
        when(mallAppContextService.isShopMode()).thenReturn(false);
        when(fullTextSearchService.searchProduct(eq("shoe"), eq(ProductSortEnum.DEFAULT), isNull(), eq(20)))
                .thenThrow(new IllegalStateException("index unavailable"));
        when(productSpuRepo.findAppPage(any(Page.class), eq(Collections.singleton(1L)), any()))
                .thenReturn(this.emptyPage(1, 20));

        AppProductQueryVo result = service.query(query);

        assertEquals(0, result.getTotal());
        assertFalse(result.getHasMore());
        verify(productSpuRepo).findAppPage(any(Page.class), eq(Collections.singleton(1L)), any());
    }

    @Test
    void sqlFiltersAndPageSizeAreAppliedBeforePaging() {
        ProductSpuQueryDto query = this.query("yellow", "4", "2", 999);
        query.setCategoryId(8L);
        query.setMinPrice(new BigDecimal("10.00"));
        query.setMaxPrice(new BigDecimal("30.00"));
        when(mallAppContextService.queryVisibleShopIds()).thenReturn(Collections.singleton(1L));
        when(mallAppContextService.isShopMode()).thenReturn(false);
        Page<ProductSpuEntity> page = new Page<>(2, 50, 101L);
        page.setRecords(Collections.nCopies(50, this.spu(5L, 1L, true)));
        when(productSpuRepo.findAppPage(any(Page.class), eq(Collections.singleton(1L)), any()))
                .thenReturn(page);

        AppProductQueryVo result = service.query(query);

        ArgumentCaptor<Page> pageCaptor = ArgumentCaptor.forClass(Page.class);
        ArgumentCaptor<ProductSpuSearchQuery> queryCaptor = ArgumentCaptor.forClass(ProductSpuSearchQuery.class);
        verify(productSpuRepo).findAppPage(pageCaptor.capture(), eq(Collections.singleton(1L)), queryCaptor.capture());
        assertEquals(50, pageCaptor.getValue().getSize());
        assertEquals(2L, pageCaptor.getValue().getCurrent());
        assertEquals("yellow", queryCaptor.getValue().getKeyword());
        assertEquals(8L, queryCaptor.getValue().getCategoryId());
        assertEquals(new BigDecimal("10.00"), queryCaptor.getValue().getMinPrice());
        assertEquals(new BigDecimal("30.00"), queryCaptor.getValue().getMaxPrice());
        assertEquals(101, result.getTotal());
        assertTrue(result.getHasMore());
        assertEquals("3", result.getScrollToken());
        verifyNoInteractions(fullTextSearchService);
    }

    @Test
    void fullTextTotalAndHasMoreUseShopAndEnabledFilteredResults() {
        ProductSpuQueryDto query = this.query("shoe", "1", null, 20);
        when(mallAppContextService.queryVisibleShopIds()).thenReturn(Collections.singleton(1L));
        when(mallAppContextService.isShopMode()).thenReturn(false);
        SearchResponse response = new SearchResponse();
        SearchResponseHits hits = new SearchResponseHits();
        hits.setTotal(99);
        hits.setHits(Arrays.asList(this.hit(1L), this.hit(2L), this.hit(3L)));
        response.setHits(hits);
        when(fullTextSearchService.searchProduct(eq("shoe"), eq(ProductSortEnum.DEFAULT), isNull(), eq(20)))
                .thenReturn(response);
        when(productSpuRepo.findListByIds(Arrays.asList(1L, 2L, 3L)))
                .thenReturn(Arrays.asList(this.spu(1L, 1L, true), this.spu(2L, 1L, false),
                        this.spu(3L, 2L, true)));

        AppProductQueryVo result = service.query(query);

        assertEquals(1, result.getTotal());
        assertEquals(1, result.getData().size());
        assertEquals(1L, result.getData().get(0).getId());
        assertFalse(result.getHasMore());
        assertNull(result.getScrollToken());
    }

    @Test
    void detailReturnsVideoOnlyWhenShopFeatureIsEnabled() {
        ProductSpuEntity product = this.spu(1L, 1L, true);
        product.setVideoFileKey("video.mp4");
        product.setVideoCoverFileKey("cover.png");
        ShopEntity shop = new ShopEntity();
        shop.setId(1L);
        shop.setVideoEnabled(true);
        when(productSpuRepo.getOneById(1L)).thenReturn(product);
        when(shopRepo.getOneById(1L)).thenReturn(shop);

        ProductDetailVo result = service.detail(1L);

        assertEquals("video.mp4", result.getProduct().getVideoFileKey());
        assertEquals("cover.png", result.getProduct().getVideoCoverFileKey());
    }

    @Test
    void detailHidesVideoWhenShopFeatureIsDisabled() {
        ProductSpuEntity product = this.spu(1L, 1L, true);
        product.setVideoFileKey("video.mp4");
        product.setVideoCoverFileKey("cover.png");
        ShopEntity shop = new ShopEntity();
        shop.setId(1L);
        shop.setVideoEnabled(false);
        when(productSpuRepo.getOneById(1L)).thenReturn(product);
        when(shopRepo.getOneById(1L)).thenReturn(shop);

        ProductDetailVo result = service.detail(1L);

        assertNull(result.getProduct().getVideoFileKey());
        assertNull(result.getProduct().getVideoCoverFileKey());
    }

    @Test
    void reversePriceRangeIsRejectedBeforeSearch() {
        ProductSpuQueryDto query = this.query("shoe", "1", null, 20);
        query.setMinPrice(new BigDecimal("30.00"));
        query.setMaxPrice(new BigDecimal("10.00"));

        assertThrows(BaseException.class, () -> service.query(query));

        verifyNoInteractions(mallAppContextService, fullTextSearchService, productSpuRepo);
    }

    private ProductSpuQueryDto query(String keyword, String sortBy, String scrollToken, Integer pageSize) {
        ProductSpuQueryDto query = new ProductSpuQueryDto();
        query.setKeyword(keyword);
        query.setSortBy(sortBy);
        query.setScrollToken(scrollToken);
        query.setPageSize(pageSize);
        return query;
    }

    private Page<ProductSpuEntity> emptyPage(long current, long size) {
        Page<ProductSpuEntity> page = new Page<>(current, size, 0L);
        page.setRecords(Collections.emptyList());
        return page;
    }

    private ProductSpuEntity spu(Long id, Long shopId, boolean enabled) {
        ProductSpuEntity spu = new ProductSpuEntity();
        spu.setId(id);
        spu.setShopId(shopId);
        spu.setIsEnabled(enabled);
        spu.setName("shoe-" + id);
        return spu;
    }

    private HitsHits hit(Long id) {
        HitsHits hit = new HitsHits();
        hit.setId(id);
        return hit;
    }
}
