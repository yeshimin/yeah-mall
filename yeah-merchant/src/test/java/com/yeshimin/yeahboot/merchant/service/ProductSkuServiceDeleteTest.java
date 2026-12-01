package com.yeshimin.yeahboot.merchant.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.domain.entity.GroupBuySkuEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderItemEntity;
import com.yeshimin.yeahboot.data.domain.entity.PointsOrderEntity;
import com.yeshimin.yeahboot.data.domain.entity.ProductSkuEntity;
import com.yeshimin.yeahboot.data.domain.entity.SeckillSkuEntity;
import com.yeshimin.yeahboot.data.domain.entity.ProductSpuEntity;
import com.yeshimin.yeahboot.data.repository.CartItemRepo;
import com.yeshimin.yeahboot.data.repository.GroupBuySkuRepo;
import com.yeshimin.yeahboot.data.repository.OrderItemRepo;
import com.yeshimin.yeahboot.data.repository.PointsOrderRepo;
import com.yeshimin.yeahboot.data.repository.ProductSkuRepo;
import com.yeshimin.yeahboot.data.repository.ProductSkuSpecRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpuRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpecOptDefRepo;
import com.yeshimin.yeahboot.data.repository.SeckillSkuRepo;
import com.yeshimin.yeahboot.service.OrderSnapshotStorageService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductSkuServiceDeleteTest {

    @Mock
    private ProductSkuRepo productSkuRepo;
    @Mock
    private ProductSpuRepo productSpuRepo;
    @Mock
    private OrderItemRepo orderItemRepo;
    @Mock
    private PointsOrderRepo pointsOrderRepo;
    @Mock
    private SeckillSkuRepo seckillSkuRepo;
    @Mock
    private GroupBuySkuRepo groupBuySkuRepo;
    @Mock(answer = Answers.RETURNS_SELF)
    private LambdaQueryChainWrapper<OrderItemEntity> orderItemQuery;
    @Mock(answer = Answers.RETURNS_SELF)
    private LambdaQueryChainWrapper<PointsOrderEntity> pointsOrderQuery;
    @Mock(answer = Answers.RETURNS_SELF)
    private LambdaQueryChainWrapper<SeckillSkuEntity> seckillSkuQuery;
    @Mock(answer = Answers.RETURNS_SELF)
    private LambdaQueryChainWrapper<GroupBuySkuEntity> groupBuySkuQuery;
    @Mock
    private ProductSkuSpecRepo productSkuSpecRepo;
    @Mock
    private ProductSpecOptDefRepo productSpecOptDefRepo;
    @Mock
    private CartItemRepo cartItemRepo;
    @Mock
    private FullTextSearchService fullTextSearchService;
    @Mock
    private OrderSnapshotStorageService orderSnapshotStorageService;
    @InjectMocks
    private ProductSkuService service;

    @BeforeAll
    static void initEntityMetadata() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        assistant.setCurrentNamespace("ProductSkuServiceDeleteTest");
        TableInfoHelper.initTableInfo(assistant, OrderItemEntity.class);
        TableInfoHelper.initTableInfo(assistant, PointsOrderEntity.class);
        TableInfoHelper.initTableInfo(assistant, SeckillSkuEntity.class);
        TableInfoHelper.initTableInfo(assistant, GroupBuySkuEntity.class);
    }

    @BeforeEach
    void mockReferenceQueries() {
        lenient().when(orderItemRepo.lambdaQuery()).thenReturn(orderItemQuery);
        lenient().when(pointsOrderRepo.lambdaQuery()).thenReturn(pointsOrderQuery);
        lenient().when(seckillSkuRepo.lambdaQuery()).thenReturn(seckillSkuQuery);
        lenient().when(groupBuySkuRepo.lambdaQuery()).thenReturn(groupBuySkuQuery);
    }

    @Test
    void rejectsSkuReferencedByGroupBuyActivity() {
        mockExistingSku();
        when(groupBuySkuQuery.count()).thenReturn(1L);

        assertThrows(BaseException.class, () -> service.delete(1L, Collections.singletonList(10L)));
        verify(productSkuRepo, never()).removeByIds(any());
    }

    @Test
    void rejectsSkuReferencedByOrder() {
        mockExistingSku();
        when(orderItemQuery.count()).thenReturn(1L);

        assertThrows(BaseException.class, () -> service.delete(1L, Collections.singletonList(10L)));
        verify(productSkuRepo, never()).removeByIds(any());
    }

    @Test
    void deletesUnreferencedSku() {
        mockExistingSku();
        ProductSpuEntity spu = new ProductSpuEntity();
        spu.setId(1L);
        when(productSpuRepo.getOneById(1L)).thenReturn(spu);
        when(productSkuRepo.findListBySpuId(1L)).thenReturn(Collections.emptyList());
        when(productSkuSpecRepo.findListBySpuId(1L)).thenReturn(Collections.emptyList());
        when(productSpecOptDefRepo.findListByIds(any())).thenReturn(Collections.emptyList());

        service.delete(1L, Collections.singletonList(10L));

        verify(productSkuRepo).removeByIds(Collections.singletonList(10L));
        verify(orderSnapshotStorageService).releaseIfUnreferenced("sku-image-key");
    }

    private void mockExistingSku() {
        ProductSkuEntity sku = new ProductSkuEntity();
        sku.setId(10L);
        sku.setSpuId(1L);
        sku.setLockedStock(0);
        sku.setMainImage("sku-image-key");
        when(productSkuRepo.listByIds(Collections.singletonList(10L))).thenReturn(Collections.singletonList(sku));
    }
}
