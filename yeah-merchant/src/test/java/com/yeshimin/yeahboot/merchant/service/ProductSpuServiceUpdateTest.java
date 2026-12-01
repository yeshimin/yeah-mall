package com.yeshimin.yeahboot.merchant.service;

import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.domain.entity.ProductCategoryEntity;
import com.yeshimin.yeahboot.data.domain.entity.ProductSpecOptDefEntity;
import com.yeshimin.yeahboot.data.domain.entity.ProductSpuDetailImageEntity;
import com.yeshimin.yeahboot.data.domain.entity.ProductSpuEntity;
import com.yeshimin.yeahboot.data.repository.ProductCategoryRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpuDetailImageRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpuRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpecDefRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpecOptDefRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpecOptRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpecRepo;
import com.yeshimin.yeahboot.merchant.domain.dto.ProductSpuUpdateDto;
import com.yeshimin.yeahboot.merchant.domain.dto.SpecOptDto;
import com.yeshimin.yeahboot.storage.StorageManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductSpuServiceUpdateTest {

    @Mock
    private PermissionService permissionService;
    @Mock
    private FullTextSearchService fullTextSearchService;
    @Mock
    private ProductSpuRepo productSpuRepo;
    @Mock
    private ProductSpecDefRepo productSpecDefRepo;
    @Mock
    private ProductSpecOptDefRepo productSpecOptDefRepo;
    @Mock
    private ProductSpecRepo productSpecRepo;
    @Mock
    private ProductSpecOptRepo productSpecOptRepo;
    @Mock
    private ProductCategoryRepo productCategoryRepo;
    @Mock
    private ProductSpuDetailImageRepo productSpuDetailImageRepo;
    @Mock
    private StorageManager storageManager;
    @Mock
    private ProductVideoValidationService productVideoValidationService;
    @InjectMocks
    private ProductSpuService service;

    private ProductSpuEntity old;
    private ProductSpuUpdateDto dto;

    @BeforeEach
    void setUp() {
        old = new ProductSpuEntity();
        old.setId(10L);
        old.setMchId(7L);
        old.setShopId(2L);
        old.setCategoryId(3L);
        old.setName("原商品名称");
        old.setSubtitle("原副标题");
        old.setDetailDesc("原详情");
        old.setMainImage("main-key");
        old.setVideoFileKey("old-video");
        old.setVideoCoverFileKey("old-cover");
        old.setIsEnabled(false);

        dto = new ProductSpuUpdateDto();
        dto.setId(10L);
        dto.setShopId(2L);

        lenient().when(permissionService.getSpu(2L, 10L)).thenReturn(old);
        lenient().when(productSpuRepo.updateById(old)).thenReturn(true);
    }

    @Test
    void preservesAllFieldsWhenNull() {
        assertTrue(service.update(7L, dto));

        assertEquals(Long.valueOf(3L), old.getCategoryId());
        assertEquals("原商品名称", old.getName());
        assertEquals("原副标题", old.getSubtitle());
        assertEquals("原详情", old.getDetailDesc());
        assertEquals("main-key", old.getMainImage());
        assertEquals("old-video", old.getVideoFileKey());
        assertEquals("old-cover", old.getVideoCoverFileKey());
        verifyNoInteractions(productCategoryRepo, productSpecRepo, productSpecOptRepo,
                productSpuDetailImageRepo, storageManager, productVideoValidationService);
    }

    @Test
    void updatesSubtitleAndDetailDescWithEmptyStrings() {
        dto.setSubtitle("");
        dto.setDetailDesc("");

        assertTrue(service.update(7L, dto));

        assertEquals("", old.getSubtitle());
        assertEquals("", old.getDetailDesc());
        verify(productSpuRepo).updateById(old);
    }

    @Test
    void updatesCategoryAndNameWhenProvided() {
        dto.setCategoryId(4L);
        dto.setName("新商品名称");
        ProductCategoryEntity category = new ProductCategoryEntity();
        category.setId(4L);
        category.setShopId(2L);
        category.setLevel(2);
        when(productCategoryRepo.findOneById(4L)).thenReturn(category);
        when(productCategoryRepo.countByParentId(4L)).thenReturn(0L);

        assertTrue(service.update(7L, dto));

        assertEquals(Long.valueOf(4L), old.getCategoryId());
        assertEquals("新商品名称", old.getName());
        verify(productSpuRepo).countByShopIdAndName(2L, "新商品名称");
    }

    @Test
    void rejectsSpuOutsideCurrentShopBeforeWriting() {
        when(permissionService.getSpu(2L, 10L)).thenThrow(new RuntimeException("无该SPU权限"));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> service.update(7L, dto));

        assertEquals("无该SPU权限", exception.getMessage());
        verify(productSpuRepo, never()).updateById(any(ProductSpuEntity.class));
        verifyNoInteractions(productCategoryRepo, productSpecDefRepo, productSpecOptDefRepo,
                productSpecRepo, productSpecOptRepo, productSpuDetailImageRepo,
                storageManager, productVideoValidationService);
    }

    @Test
    void rejectsBlankNameWithoutWriting() {
        dto.setName("");

        BaseException exception = assertThrows(BaseException.class, () -> service.update(7L, dto));

        assertEquals("商品名称不能为空", exception.getMessage());
        verify(productSpuRepo, never()).updateById(any(ProductSpuEntity.class));
        verifyNoInteractions(productSpecRepo, productSpecOptRepo, storageManager, productVideoValidationService);
    }

    @Test
    void rejectsNonPositiveCategoryIdWithoutWriting() {
        dto.setCategoryId(0L);

        BaseException exception = assertThrows(BaseException.class, () -> service.update(7L, dto));

        assertEquals("商品分类ID必须大于0", exception.getMessage());
        verifyNoInteractions(productCategoryRepo);
        verify(productSpuRepo, never()).updateById(any(ProductSpuEntity.class));
    }

    @Test
    void rejectsSubtitleBeyondConfiguredLengthWithoutWriting() {
        dto.setSubtitle(String.join("", Collections.nCopies(129, "字")));

        BaseException exception = assertThrows(BaseException.class, () -> service.update(7L, dto));

        assertEquals("商品副标题不能超过128个字符", exception.getMessage());
        verify(productSpuRepo, never()).updateById(any(ProductSpuEntity.class));
    }

    @Test
    void preservesSpecsWhenNull() {
        assertTrue(service.update(7L, dto));

        verifyNoInteractions(productSpecDefRepo, productSpecOptDefRepo, productSpecRepo, productSpecOptRepo);
    }

    @Test
    void clearsSpecsWhenEmptyList() {
        dto.setSpecs(Collections.emptyList());

        assertTrue(service.update(7L, dto));

        verify(productSpecRepo).deleteBySpuId(10L);
        verify(productSpecOptRepo).deleteBySpuId(10L);
        verify(productSpecRepo).saveBatch(Collections.emptyList());
        verify(productSpecOptRepo).saveBatch(Collections.emptyList());
    }

    @Test
    void replacesSpecsWhenNonEmptyList() {
        SpecOptDto spec = new SpecOptDto();
        spec.setSpecId(5L);
        spec.setOptIds(Collections.singletonList(8L));
        dto.setSpecs(Collections.singletonList(spec));
        when(productSpecDefRepo.countByIdsAndShopId(Collections.singletonList(5L), 2L)).thenReturn(1L);
        ProductSpecOptDefEntity option = new ProductSpecOptDefEntity();
        option.setId(8L);
        option.setSpecId(5L);
        when(productSpecOptDefRepo.findListByIdsAndShopId(Collections.singletonList(8L), 2L))
                .thenReturn(Collections.singletonList(option));

        assertTrue(service.update(7L, dto));

        verify(productSpecRepo).deleteBySpuId(10L);
        verify(productSpecOptRepo).deleteBySpuId(10L);
        verify(productSpecRepo).saveBatch(anyList());
        verify(productSpecOptRepo).saveBatch(anyList());
    }

    @Test
    void rejectsMalformedSpecsBeforeWriting() {
        SpecOptDto spec = new SpecOptDto();
        spec.setSpecId(5L);
        spec.setOptIds(Collections.singletonList(null));
        dto.setSpecs(Collections.singletonList(spec));

        BaseException exception = assertThrows(BaseException.class, () -> service.update(7L, dto));

        assertEquals("规格选项ID不能为空且必须大于0", exception.getMessage());
        verify(productSpuRepo, never()).updateById(any(ProductSpuEntity.class));
        verifyNoInteractions(productSpecDefRepo, productSpecOptDefRepo, productSpecRepo, productSpecOptRepo);
    }

    @Test
    void rejectsDuplicateSpecIdsBeforeWriting() {
        SpecOptDto spec = new SpecOptDto();
        spec.setSpecId(5L);
        spec.setOptIds(Collections.singletonList(8L));
        dto.setSpecs(Collections.nCopies(2, spec));

        BaseException exception = assertThrows(BaseException.class, () -> service.update(7L, dto));

        assertEquals("商品规格ID不能重复", exception.getMessage());
        verify(productSpuRepo, never()).updateById(any(ProductSpuEntity.class));
        verifyNoInteractions(productSpecDefRepo, productSpecOptDefRepo, productSpecRepo, productSpecOptRepo);
    }

    @Test
    void rejectsDuplicateOptionIdsBeforeWriting() {
        SpecOptDto spec = new SpecOptDto();
        spec.setSpecId(5L);
        spec.setOptIds(Collections.nCopies(2, 8L));
        dto.setSpecs(Collections.singletonList(spec));

        BaseException exception = assertThrows(BaseException.class, () -> service.update(7L, dto));

        assertEquals("规格选项ID不能重复", exception.getMessage());
        verify(productSpuRepo, never()).updateById(any(ProductSpuEntity.class));
        verifyNoInteractions(productSpecDefRepo, productSpecOptDefRepo, productSpecRepo, productSpecOptRepo);
    }

    @Test
    void rejectsOptionsBelongingToAnotherSpecBeforeWriting() {
        SpecOptDto spec = new SpecOptDto();
        spec.setSpecId(5L);
        spec.setOptIds(Collections.singletonList(8L));
        dto.setSpecs(Collections.singletonList(spec));
        when(productSpecDefRepo.countByIdsAndShopId(Collections.singletonList(5L), 2L)).thenReturn(1L);
        ProductSpecOptDefEntity option = new ProductSpecOptDefEntity();
        option.setId(8L);
        option.setSpecId(9L);
        when(productSpecOptDefRepo.findListByIdsAndShopId(Collections.singletonList(8L), 2L))
                .thenReturn(Collections.singletonList(option));

        BaseException exception = assertThrows(BaseException.class, () -> service.update(7L, dto));

        assertEquals("规格[9]不可引用其他规格[5]下的选项[8]", exception.getMessage());
        verify(productSpecRepo, never()).deleteBySpuId(10L);
        verify(productSpecOptRepo, never()).deleteBySpuId(10L);
    }

    @Test
    void rejectsSpecsOutsideCurrentShopWithoutChangingSpecs() {
        SpecOptDto spec = new SpecOptDto();
        spec.setSpecId(5L);
        spec.setOptIds(Collections.singletonList(8L));
        dto.setSpecs(Collections.singletonList(spec));
        when(productSpecDefRepo.countByIdsAndShopId(Collections.singletonList(5L), 2L)).thenReturn(0L);

        BaseException exception = assertThrows(BaseException.class, () -> service.update(7L, dto));

        assertEquals("包含无权限的规格ID", exception.getMessage());
        verify(productSpecRepo, never()).deleteBySpuId(10L);
        verify(productSpecOptRepo, never()).deleteBySpuId(10L);
    }

    @Test
    void rejectsOptionsOutsideCurrentShopWithoutChangingSpecs() {
        SpecOptDto spec = new SpecOptDto();
        spec.setSpecId(5L);
        spec.setOptIds(Collections.singletonList(8L));
        dto.setSpecs(Collections.singletonList(spec));
        when(productSpecDefRepo.countByIdsAndShopId(Collections.singletonList(5L), 2L)).thenReturn(1L);
        when(productSpecOptDefRepo.findListByIdsAndShopId(Collections.singletonList(8L), 2L))
                .thenReturn(Collections.emptyList());

        assertThrows(BaseException.class, () -> service.update(7L, dto));

        verify(productSpecRepo, never()).deleteBySpuId(10L);
        verify(productSpecOptRepo, never()).deleteBySpuId(10L);
    }

    @Test
    void ignoresNullVideoAndCover() {
        assertTrue(service.update(7L, dto));

        assertEquals("old-video", old.getVideoFileKey());
        assertEquals("old-cover", old.getVideoCoverFileKey());
        verifyNoInteractions(storageManager, productVideoValidationService);
    }

    @Test
    void preservesNullLegacyMediaWhenNull() {
        old.setVideoFileKey(null);
        old.setVideoCoverFileKey(null);

        assertTrue(service.update(7L, dto));

        assertNull(old.getVideoFileKey());
        assertNull(old.getVideoCoverFileKey());
        verifyNoInteractions(storageManager, productVideoValidationService);
    }

    @Test
    void clearsVideoAndCoverWithEmptyStrings() {
        dto.setVideoFileKey("");
        dto.setVideoCoverFileKey("");

        assertTrue(service.update(7L, dto));

        assertEquals("", old.getVideoFileKey());
        assertEquals("", old.getVideoCoverFileKey());
        verify(productVideoValidationService).validate("", "");
        verify(storageManager).unmarkUse("old-video");
        verify(storageManager).unmarkUse("old-cover");
        verify(storageManager, never()).markUse(anyString());
    }

    @Test
    void replacesVideoAndCoverWhenProvided() {
        dto.setVideoFileKey("new-video");
        dto.setVideoCoverFileKey("new-cover");

        assertTrue(service.update(7L, dto));

        assertEquals("new-video", old.getVideoFileKey());
        assertEquals("new-cover", old.getVideoCoverFileKey());
        verify(productVideoValidationService).validate("new-video", "new-cover");
        verify(storageManager).unmarkUse("old-video");
        verify(storageManager).unmarkUse("old-cover");
        verify(storageManager).markUse("new-video");
        verify(storageManager).markUse("new-cover");
    }

    @Test
    void rejectsCoverWithoutVideoBeforeWriting() {
        old.setVideoFileKey(null);
        old.setVideoCoverFileKey(null);
        dto.setVideoCoverFileKey("new-cover");

        BaseException exception = assertThrows(BaseException.class, () -> service.update(7L, dto));

        assertEquals("请先选择商品视频", exception.getMessage());
        verify(productSpuRepo, never()).updateById(any(ProductSpuEntity.class));
        verifyNoInteractions(storageManager, productVideoValidationService);
    }

    @Test
    void clearsCoverOnlyWhenExplicitlyCleared() {
        dto.setVideoCoverFileKey("");

        assertTrue(service.update(7L, dto));

        assertEquals("old-video", old.getVideoFileKey());
        assertEquals("", old.getVideoCoverFileKey());
        verify(productVideoValidationService).validate("old-video", "");
        verify(storageManager).unmarkUse("old-cover");
        verify(storageManager, never()).unmarkUse("old-video");
        verify(storageManager, never()).markUse(anyString());
    }

    @Test
    void rejectsClearingVideoWhileKeepingCover() {
        dto.setVideoFileKey("");

        BaseException exception = assertThrows(BaseException.class, () -> service.update(7L, dto));

        assertEquals("请先选择商品视频", exception.getMessage());
        assertEquals("old-video", old.getVideoFileKey());
        assertEquals("old-cover", old.getVideoCoverFileKey());
        verify(productSpuRepo, never()).updateById(any(ProductSpuEntity.class));
        verifyNoInteractions(storageManager, productVideoValidationService);
    }

    @Test
    void ignoresNullDetailImages() {
        assertTrue(service.update(7L, dto));

        verifyNoInteractions(productSpuDetailImageRepo, storageManager);
    }

    @Test
    void clearsDetailImagesWithEmptyList() {
        dto.setDetailImages(Collections.emptyList());
        ProductSpuDetailImageEntity oldImage = new ProductSpuDetailImageEntity();
        oldImage.setId(20L);
        oldImage.setImageUrl("old-detail");
        when(productSpuDetailImageRepo.findListBySpuId(10L)).thenReturn(Collections.singletonList(oldImage));
        when(productSpuDetailImageRepo.findImageUrlListBySpuId(10L)).thenReturn(Collections.singletonList("old-detail"));

        assertTrue(service.update(7L, dto));

        verify(storageManager).unmarkUse("old-detail");
        verify(productSpuDetailImageRepo).removeByIds(Collections.singletonList(oldImage));
        verify(productSpuDetailImageRepo).createMany(old, Collections.emptyList());
    }

    @Test
    void replacesDetailImagesWhenNonEmptyList() {
        dto.setDetailImages(Collections.singletonList("new-detail"));
        ProductSpuDetailImageEntity oldImage = new ProductSpuDetailImageEntity();
        oldImage.setId(20L);
        oldImage.setImageUrl("old-detail");
        when(productSpuDetailImageRepo.findListBySpuId(10L)).thenReturn(Collections.singletonList(oldImage));
        when(productSpuDetailImageRepo.findImageUrlListBySpuId(10L)).thenReturn(Collections.singletonList("old-detail"));

        assertTrue(service.update(7L, dto));

        verify(storageManager).unmarkUse("old-detail");
        verify(storageManager).markUse("new-detail");
        verify(productSpuDetailImageRepo).removeByIds(Collections.singletonList(oldImage));
        verify(productSpuDetailImageRepo).createMany(old, Collections.singletonList("new-detail"));
    }
}
