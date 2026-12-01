package com.yeshimin.yeahboot.service;

import com.baomidou.mybatisplus.extension.conditions.update.LambdaUpdateChainWrapper;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.common.service.IdService;
import com.yeshimin.yeahboot.data.common.enums.DistributionCommissionStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.DistributionCommissionTypeEnum;
import com.yeshimin.yeahboot.data.common.enums.DistributionEventTypeEnum;
import com.yeshimin.yeahboot.data.common.enums.DistributionPayoutStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.DistributionProductScopeEnum;
import com.yeshimin.yeahboot.data.common.enums.OrderStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.OrderTypeEnum;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionCommissionEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionConfigEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionEventEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPayoutEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionProductRateEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderItemEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderRefundEntity;
import com.yeshimin.yeahboot.data.repository.GroupBuySpuRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionCommissionRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionConfigRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionEventRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionPayoutRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionRelationRepo;
import com.yeshimin.yeahboot.data.repository.MemberRepo;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import com.yeshimin.yeahboot.data.repository.SeckillSpuRepo;
import com.yeshimin.yeahboot.data.repository.ShopRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstructionWithAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DistributionCommissionLifecycleTest {

    @Mock
    private ShopDistributionService shopDistributionService;
    @Mock
    private MchDistributionConfigRepo configRepo;
    @Mock
    private MchDistributionCommissionRepo commissionRepo;
    @Mock
    private MchDistributionPayoutRepo payoutRepo;
    @Mock
    private MchDistributionEventRepo eventRepo;
    @Mock
    private MchDistributionRelationRepo relationRepo;
    @Mock
    private OrderRepo orderRepo;
    @Mock
    private SeckillSpuRepo seckillSpuRepo;
    @Mock
    private GroupBuySpuRepo groupBuySpuRepo;
    @Mock
    private MemberRepo memberRepo;
    @Mock
    private ShopRepo shopRepo;
    @Mock
    private IdService idService;
    @InjectMocks
    private DistributionCommissionService service;

    @Test
    void createForOrderGeneratesTwoLevelCommissionsFromBusinessAmount() {
        OrderEntity order = order(new BigDecimal("100.00"), new BigDecimal("20.00"));
        order.setOrderType(Integer.valueOf(OrderTypeEnum.NORMAL.getValue()));
        OrderItemEntity firstItem = item(11L, 101L, new BigDecimal("60.00"));
        OrderItemEntity secondItem = item(12L, 102L, new BigDecimal("40.00"));
        stubEnabledConfig(new BigDecimal("10"), new BigDecimal("5"), 2,
                DistributionProductScopeEnum.ALL);
        when(shopDistributionService.resolvePromoters(1L, 3L)).thenReturn(twoLevelPromoters());

        try (MockedConstruction<MchDistributionCommissionEntity> commissions =
                     mockInsertableConstruction(MchDistributionCommissionEntity.class);
             MockedConstruction<MchDistributionEventEntity> events =
                     mockInsertableConstruction(MchDistributionEventEntity.class)) {
            service.createForOrder(order, Arrays.asList(firstItem, secondItem));

            assertEquals(4, commissions.constructed().size());
            MchDistributionCommissionEntity first = commissions.constructed().get(0);
            assertEquals(new BigDecimal("48.00"), first.getBaseAmount());
            assertEquals(new BigDecimal("4.80"), first.getAmount());
            assertEquals(Integer.valueOf(1), first.getLevel());
            assertEquals(2L, first.getPromoterMemberId());
            assertEquals(DistributionCommissionStatusEnum.WAIT_ORDER.getValue(), first.getStatus());
            assertEquals(Integer.valueOf(7), first.getFreezeDays());

            MchDistributionCommissionEntity secondLevel = commissions.constructed().get(1);
            assertEquals(new BigDecimal("48.00"), secondLevel.getBaseAmount());
            assertEquals(new BigDecimal("2.40"), secondLevel.getAmount());
            assertEquals(Integer.valueOf(2), secondLevel.getLevel());
            assertEquals(3L, secondLevel.getPromoterMemberId());

            MchDistributionCommissionEntity last = commissions.constructed().get(3);
            assertEquals(new BigDecimal("32.00"), last.getBaseAmount());
            assertEquals(new BigDecimal("1.60"), last.getAmount());
            commissions.constructed().forEach(commission -> verify(commission).insert());

            assertEquals(2, events.constructed().size());
            events.constructed().forEach(event -> {
                assertEquals(DistributionEventTypeEnum.ORDER.getValue(), event.getEventType());
                assertEquals(new BigDecimal("80.00"), event.getAmount());
                verify(eventRepo).insertIdempotent(event);
            });
        }
    }

    @Test
    void createForOrderUsesProductRateOverrideAndFallsBackPerLevel() {
        OrderEntity order = order(new BigDecimal("100.00"), BigDecimal.ZERO);
        order.setOrderType(Integer.valueOf(OrderTypeEnum.NORMAL.getValue()));
        OrderItemEntity item = item(11L, 101L, new BigDecimal("100.00"));
        stubEnabledConfig(new BigDecimal("10"), new BigDecimal("5"), 2,
                DistributionProductScopeEnum.ALL);
        when(shopDistributionService.resolvePromoters(1L, 3L)).thenReturn(twoLevelPromoters());
        MchDistributionProductRateEntity override = new MchDistributionProductRateEntity();
        override.setLevel1Rate(new BigDecimal("20"));
        when(shopDistributionService.findProductRate(1L, 101L)).thenReturn(override);

        try (MockedConstruction<MchDistributionCommissionEntity> commissions =
                     mockInsertableConstruction(MchDistributionCommissionEntity.class);
             MockedConstruction<MchDistributionEventEntity> events =
                     mockInsertableConstruction(MchDistributionEventEntity.class)) {
            service.createForOrder(order, Collections.singletonList(item));

            assertEquals(2, commissions.constructed().size());
            assertEquals(new BigDecimal("20"), commissions.constructed().get(0).getRate());
            assertEquals(new BigDecimal("20.00"), commissions.constructed().get(0).getAmount());
            assertEquals(new BigDecimal("5"), commissions.constructed().get(1).getRate());
            assertEquals(new BigDecimal("5.00"), commissions.constructed().get(1).getAmount());
            assertEquals(2, events.constructed().size());
        }
    }

    @Test
    void createForOrderSkipsSelectedProductWithoutRateAndDisabledProduct() {
        OrderEntity order = order(new BigDecimal("200.00"), BigDecimal.ZERO);
        order.setOrderType(Integer.valueOf(OrderTypeEnum.NORMAL.getValue()));
        OrderItemEntity unselected = item(11L, 101L, new BigDecimal("100.00"));
        OrderItemEntity disabled = item(12L, 102L, new BigDecimal("100.00"));
        stubEnabledConfig(new BigDecimal("10"), new BigDecimal("5"), 1,
                DistributionProductScopeEnum.SELECTED);
        when(shopDistributionService.resolvePromoters(1L, 3L))
                .thenReturn(Collections.singletonMap(1, 2L));
        when(shopDistributionService.findProductRate(1L, 101L)).thenReturn(null);
        MchDistributionProductRateEntity disabledRate = new MchDistributionProductRateEntity();
        disabledRate.setIsEnabled(false);
        when(shopDistributionService.findProductRate(1L, 102L)).thenReturn(disabledRate);

        try (MockedConstruction<MchDistributionCommissionEntity> commissions =
                     mockInsertableConstruction(MchDistributionCommissionEntity.class);
             MockedConstruction<MchDistributionEventEntity> events =
                     mockInsertableConstruction(MchDistributionEventEntity.class)) {
            service.createForOrder(order, Arrays.asList(unselected, disabled));

            assertTrue(commissions.constructed().isEmpty());
            assertEquals(1, events.constructed().size());
        }
    }

    @Test
    void createForOrderSkipsCommissionBelowOneCent() {
        OrderEntity order = order(new BigDecimal("0.40"), BigDecimal.ZERO);
        order.setOrderType(Integer.valueOf(OrderTypeEnum.NORMAL.getValue()));
        OrderItemEntity item = item(11L, 101L, new BigDecimal("0.40"));
        stubEnabledConfig(new BigDecimal("1"), BigDecimal.ZERO, 1,
                DistributionProductScopeEnum.ALL);
        when(shopDistributionService.resolvePromoters(1L, 3L))
                .thenReturn(Collections.singletonMap(1, 2L));

        try (MockedConstruction<MchDistributionCommissionEntity> commissions =
                     mockInsertableConstruction(MchDistributionCommissionEntity.class);
             MockedConstruction<MchDistributionEventEntity> events =
                     mockInsertableConstruction(MchDistributionEventEntity.class)) {
            service.createForOrder(order, Collections.singletonList(item));

            assertTrue(commissions.constructed().isEmpty());
            assertEquals(1, events.constructed().size());
        }
    }

    @Test
    void createForOrderReturnsWhenDistributionDisabled() {
        OrderEntity order = order(new BigDecimal("100.00"), BigDecimal.ZERO);
        MchDistributionConfigEntity config = new MchDistributionConfigEntity();
        config.setIsEnabled(false);
        when(configRepo.findByShopId(1L)).thenReturn(config);

        service.createForOrder(order, Collections.singletonList(item(11L, 101L, new BigDecimal("100.00"))));

        verifyNoInteractions(shopDistributionService);
        verify(commissionRepo, never()).countByOrderId(any());
    }

    @Test
    void createForOrderReturnsWhenCommissionsAlreadyExist() {
        OrderEntity order = order(new BigDecimal("100.00"), BigDecimal.ZERO);
        stubEnabledConfig(new BigDecimal("10"), BigDecimal.ZERO, 1,
                DistributionProductScopeEnum.ALL);
        when(commissionRepo.countByOrderId(1L)).thenReturn(1L);

        service.createForOrder(order, Collections.singletonList(item(11L, 101L, new BigDecimal("100.00"))));

        verifyNoInteractions(shopDistributionService);
    }

    @Test
    void activateForOrderActivatesOnlyWaitOrderAndRecordsCompleteEvent() {
        OrderEntity order = order(new BigDecimal("100.00"), BigDecimal.ZERO);
        MchDistributionCommissionEntity waiting = commission(11L,
                DistributionCommissionStatusEnum.WAIT_ORDER.getValue(), new BigDecimal("10.00"));
        waiting.setFreezeDays(7);
        MchDistributionCommissionEntity pending = commission(12L,
                DistributionCommissionStatusEnum.PENDING.getValue(), new BigDecimal("5.00"));
        when(commissionRepo.listByOrderIdAndType(eq(1L), any())).thenReturn(Arrays.asList(waiting, pending));
        LambdaUpdateChainWrapper<MchDistributionCommissionEntity> update = updateChain(true);

        try (MockedConstruction<MchDistributionEventEntity> events =
                     mockInsertableConstruction(MchDistributionEventEntity.class)) {
            service.activateForOrder(order);

            verify(update).set(any(), eq(DistributionCommissionStatusEnum.PENDING.getValue()));
            verify(update).update();
            assertEquals(1, events.constructed().size());
            assertEquals(DistributionEventTypeEnum.COMPLETE.getValue(),
                    events.constructed().get(0).getEventType());
            assertEquals(new BigDecimal("100.00"), events.constructed().get(0).getAmount());
            verify(eventRepo).insertIdempotent(events.constructed().get(0));
        }
    }

    @Test
    void cancelForOrderCancelsOnlyWaitOrderCommissions() {
        MchDistributionCommissionEntity waiting = commission(11L,
                DistributionCommissionStatusEnum.WAIT_ORDER.getValue(), new BigDecimal("10.00"));
        MchDistributionCommissionEntity pending = commission(12L,
                DistributionCommissionStatusEnum.PENDING.getValue(), new BigDecimal("5.00"));
        when(commissionRepo.listByOrderId(1L)).thenReturn(Arrays.asList(waiting, pending));
        LambdaUpdateChainWrapper<MchDistributionCommissionEntity> update = updateChain(true);

        service.cancelForOrder(1L);

        verify(update).set(any(), eq(DistributionCommissionStatusEnum.CANCELED.getValue()));
        verify(update).update();
        verifyNoInteractions(eventRepo);
    }

    @Test
    void createPayoutMarksEligibleSelectedCommissionsAsPaying() {
        MchDistributionConfigEntity config = new MchDistributionConfigEntity();
        config.setMinPayoutAmount(BigDecimal.ZERO);
        when(configRepo.findByShopId(1L)).thenReturn(config);
        MchDistributionCommissionEntity eligible = commission(11L,
                DistributionCommissionStatusEnum.PENDING.getValue(), new BigDecimal("5.00"));
        eligible.setAvailableTime(LocalDateTime.now().minusDays(1));
        MchDistributionCommissionEntity alreadyPaying = commission(12L,
                DistributionCommissionStatusEnum.PAYING.getValue(), new BigDecimal("3.00"));
        when(commissionRepo.listByPromoterForUpdate(1L, 2L))
                .thenReturn(Arrays.asList(eligible, alreadyPaying));
        OrderEntity completed = order(new BigDecimal("100.00"), BigDecimal.ZERO);
        completed.setStatus(OrderStatusEnum.COMPLETED.getValue());
        completed.setRefundStatus("0");
        when(orderRepo.findOneById(1L)).thenReturn(completed);
        when(idService.nextEncodedId()).thenReturn("payout-no");

        try (MockedConstruction<MchDistributionPayoutEntity> payouts = mockPayoutConstruction()) {
            MchDistributionPayoutEntity result = service.createPayout(
                    1L, 1L, 2L, Collections.singletonList(11L), "", "operator");

            assertEquals(DistributionPayoutStatusEnum.PENDING.getValue(), result.getStatus());
            assertEquals(new BigDecimal("5.00"), result.getAmount());
            assertEquals(DistributionCommissionStatusEnum.PAYING.getValue(), eligible.getStatus());
            assertEquals(30L, eligible.getPayoutId());
            assertEquals(DistributionCommissionStatusEnum.PAYING.getValue(), alreadyPaying.getStatus());
            assertEquals(1, payouts.constructed().size());
        }
    }

    @Test
    void createPayoutRejectsAmountBelowMinimum() {
        MchDistributionConfigEntity config = new MchDistributionConfigEntity();
        config.setMinPayoutAmount(new BigDecimal("10.00"));
        when(configRepo.findByShopId(1L)).thenReturn(config);
        MchDistributionCommissionEntity eligible = commission(11L,
                DistributionCommissionStatusEnum.PENDING.getValue(), new BigDecimal("5.00"));
        eligible.setAvailableTime(LocalDateTime.now().minusDays(1));
        when(commissionRepo.listByPromoterForUpdate(1L, 2L))
                .thenReturn(Collections.singletonList(eligible));
        OrderEntity completed = order(new BigDecimal("100.00"), BigDecimal.ZERO);
        completed.setStatus(OrderStatusEnum.COMPLETED.getValue());
        when(orderRepo.findOneById(1L)).thenReturn(completed);

        assertThrows(BaseException.class, () -> service.createPayout(
                1L, 1L, 2L, null, "", "operator"));
    }

    @Test
    void createPayoutRejectsWhenNoCommissionIsEligible() {
        when(commissionRepo.listByPromoterForUpdate(1L, 2L)).thenReturn(Collections.emptyList());

        assertThrows(BaseException.class, () -> service.createPayout(
                1L, 1L, 2L, null, "", "operator"));
    }

    @Test
    void cancelPayoutReturnsBatchCommissionsToPending() {
        MchDistributionPayoutEntity snapshot = new MchDistributionPayoutEntity();
        snapshot.setShopId(1L);
        snapshot.setPromoterMemberId(2L);
        when(payoutRepo.findOneById(30L)).thenReturn(snapshot);
        MchDistributionCommissionEntity commission = commission(11L,
                DistributionCommissionStatusEnum.PAYING.getValue(), new BigDecimal("5.00"));
        commission.setPayoutId(30L);
        when(commissionRepo.listByPromoterForUpdate(1L, 2L))
                .thenReturn(Collections.singletonList(commission));
        MchDistributionPayoutEntity locked = spy(new MchDistributionPayoutEntity());
        locked.setId(30L);
        locked.setShopId(1L);
        locked.setStatus(DistributionPayoutStatusEnum.PENDING.getValue());
        doReturn(true).when(locked).updateById();
        when(payoutRepo.findOneByIdForUpdate(30L)).thenReturn(locked);

        service.cancelPayout(1L, 30L);

        org.mockito.InOrder order = inOrder(commissionRepo, payoutRepo);
        order.verify(commissionRepo).listByPromoterForUpdate(1L, 2L);
        order.verify(payoutRepo).findOneByIdForUpdate(30L);
        assertEquals(DistributionPayoutStatusEnum.CANCELED.getValue(), locked.getStatus());
        assertEquals(DistributionCommissionStatusEnum.PENDING.getValue(), commission.getStatus());
        assertNull(commission.getPayoutId());
    }

    @Test
    void settledRefundDoesNotCreateClawbackCommission() {
        OrderEntity order = order(new BigDecimal("100.00"), BigDecimal.ZERO);
        MchDistributionCommissionEntity settled = commission(11L,
                DistributionCommissionStatusEnum.SETTLED.getValue(), new BigDecimal("10.00"));
        when(commissionRepo.listByOrderIdAndType(eq(1L), any()))
                .thenReturn(Collections.singletonList(settled));
        when(commissionRepo.listByPromoterForUpdate(1L, 2L))
                .thenReturn(Collections.singletonList(settled));
        MchDistributionEventEntity refundEvent = new MchDistributionEventEntity();
        refundEvent.setEventType(DistributionEventTypeEnum.REFUND.getValue());
        when(eventRepo.listByOrderId(1L)).thenReturn(Collections.singletonList(refundEvent));

        service.adjustForRefund(order, refund(new BigDecimal("0.01"), new BigDecimal("0.01")));

        assertEquals(DistributionCommissionStatusEnum.SETTLED.getValue(), settled.getStatus());
        verify(settled, never()).insert();
        verify(commissionRepo, never()).findByItemPromoterLevelType(any(), any(), any(), any());
    }

    @Test
    void paidPayoutRefundKeepsSettledCommissionWithoutClawback() {
        OrderEntity order = order(new BigDecimal("100.00"), BigDecimal.ZERO);
        MchDistributionCommissionEntity paying = commission(11L,
                DistributionCommissionStatusEnum.PAYING.getValue(), new BigDecimal("10.00"));
        paying.setPayoutId(30L);
        when(commissionRepo.listByOrderIdAndType(eq(1L), any()))
                .thenReturn(Collections.singletonList(paying));
        when(commissionRepo.listByPromoterForUpdate(1L, 2L))
                .thenReturn(Collections.singletonList(paying));
        MchDistributionPayoutEntity payout = new MchDistributionPayoutEntity();
        payout.setId(30L);
        payout.setStatus(DistributionPayoutStatusEnum.PAID.getValue());
        when(payoutRepo.findOneByIdForUpdate(30L)).thenReturn(payout);
        MchDistributionEventEntity refundEvent = new MchDistributionEventEntity();
        refundEvent.setEventType(DistributionEventTypeEnum.REFUND.getValue());
        when(eventRepo.listByOrderId(1L)).thenReturn(Collections.singletonList(refundEvent));

        service.adjustForRefund(order, refund(new BigDecimal("0.01"), new BigDecimal("0.01")));

        assertEquals(DistributionCommissionStatusEnum.SETTLED.getValue(), paying.getStatus());
        verify(paying).updateById();
        verify(commissionRepo, never()).findByItemPromoterLevelType(any(), any(), any(), any());
    }

    private void stubEnabledConfig(BigDecimal level1Rate, BigDecimal level2Rate, int levelCount,
                                   DistributionProductScopeEnum productScope) {
        MchDistributionConfigEntity config = new MchDistributionConfigEntity();
        config.setIsEnabled(true);
        config.setLevelCount(levelCount);
        config.setLevel1Rate(level1Rate);
        config.setLevel2Rate(level2Rate);
        config.setProductScope(Integer.valueOf(productScope.getValue()));
        config.setFreezeDays(7);
        when(configRepo.findByShopId(1L)).thenReturn(config);
    }

    private Map<Integer, Long> twoLevelPromoters() {
        Map<Integer, Long> promoters = new LinkedHashMap<>();
        promoters.put(1, 2L);
        promoters.put(2, 3L);
        return promoters;
    }

    private LambdaUpdateChainWrapper<MchDistributionCommissionEntity> updateChain(boolean result) {
        LambdaUpdateChainWrapper<MchDistributionCommissionEntity> update =
                mock(LambdaUpdateChainWrapper.class, RETURNS_SELF);
        when(commissionRepo.lambdaUpdate()).thenReturn(update);
        when(update.update()).thenReturn(result);
        return update;
    }

    private OrderEntity order(BigDecimal totalAmount, BigDecimal discountAmount) {
        OrderEntity order = new OrderEntity();
        order.setId(1L);
        order.setShopId(1L);
        order.setMchId(1L);
        order.setMemberId(3L);
        order.setOrderNo("order-no");
        order.setOrderType(Integer.valueOf(OrderTypeEnum.NORMAL.getValue()));
        order.setTotalAmount(totalAmount);
        order.setDiscountAmount(discountAmount);
        order.setFinalAmount(totalAmount.subtract(discountAmount));
        return order;
    }

    private OrderItemEntity item(Long id, Long spuId, BigDecimal totalPrice) {
        OrderItemEntity item = new OrderItemEntity();
        item.setId(id);
        item.setOrderId(1L);
        item.setSpuId(spuId);
        item.setSkuId(spuId + 1000);
        item.setSpuName("商品-" + spuId);
        item.setSkuName("规格-" + spuId);
        item.setTotalPrice(totalPrice);
        return item;
    }

    private OrderRefundEntity refund(BigDecimal totalAmount, BigDecimal refundAmount) {
        OrderRefundEntity refund = new OrderRefundEntity();
        refund.setTotalAmount(totalAmount);
        refund.setRefundAmount(refundAmount);
        return refund;
    }

    private MchDistributionCommissionEntity commission(Long id, String status, BigDecimal amount) {
        MchDistributionCommissionEntity commission = spy(new MchDistributionCommissionEntity());
        commission.setId(id);
        commission.setOrderId(1L);
        commission.setOrderItemId(101L);
        commission.setShopId(1L);
        commission.setMchId(1L);
        commission.setPromoterMemberId(2L);
        commission.setCommissionType(Integer.valueOf(DistributionCommissionTypeEnum.NORMAL.getValue()));
        commission.setStatus(status);
        commission.setBaseAmount(new BigDecimal("100.00"));
        commission.setAmount(amount);
        lenient().doReturn(true).when(commission).updateById();
        return commission;
    }

    private <T> MockedConstruction<T> mockInsertableConstruction(Class<T> type) {
        return mockConstructionWithAnswer(type, invocation -> {
            if ("insert".equals(invocation.getMethod().getName())) {
                return true;
            }
            return CALLS_REAL_METHODS.answer(invocation);
        });
    }

    private MockedConstruction<MchDistributionPayoutEntity> mockPayoutConstruction() {
        return mockConstructionWithAnswer(MchDistributionPayoutEntity.class, invocation -> {
            if ("insert".equals(invocation.getMethod().getName())) {
                return true;
            }
            if ("getId".equals(invocation.getMethod().getName())) {
                return 30L;
            }
            return CALLS_REAL_METHODS.answer(invocation);
        });
    }
}
