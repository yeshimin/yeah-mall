package com.yeshimin.yeahboot.service;

import com.yeshimin.yeahboot.data.common.enums.OrderStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.RefundStatusEnum;
import com.yeshimin.yeahboot.data.common.properties.MemberGrowthProperties;
import com.yeshimin.yeahboot.data.domain.entity.MemberEntity;
import com.yeshimin.yeahboot.data.domain.entity.MemberGrowthLedgerEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.repository.MemberGrowthLedgerRepo;
import com.yeshimin.yeahboot.data.repository.MemberLevelRepo;
import com.yeshimin.yeahboot.data.repository.MemberRepo;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import com.yeshimin.yeahboot.service.MemberGrowthReleaseService.ReleaseItem;
import com.yeshimin.yeahboot.service.MemberGrowthReleaseService.ReleaseStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberGrowthReleaseServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 30, 2, 30);

    @Mock
    private OrderRepo orderRepo;
    @Mock
    private MemberGrowthService memberGrowthService;
    @Mock
    private PlatformTransactionManager transactionManager;
    @Mock
    private MemberRepo memberRepo;
    @Mock
    private MemberLevelRepo memberLevelRepo;
    @Mock
    private MemberGrowthLedgerRepo memberGrowthLedgerRepo;

    private MemberGrowthReleaseService service;

    @BeforeEach
    void setUp() {
        MemberGrowthProperties properties = new MemberGrowthProperties();
        service = new MemberGrowthReleaseService(orderRepo, memberGrowthService, properties, transactionManager);
    }

    @Test
    void releaseDelayDefaultsToSevenDaysAndDueOrderIsReleased() {
        assertEquals(7, new MemberGrowthProperties().getReleaseDelayDays());
        OrderEntity order = order(10L, NOW.minusDays(7), OrderStatusEnum.COMPLETED, RefundStatusEnum.NONE);
        this.stubSingleCandidate(order);

        List<ReleaseItem> results = service.releaseDueOrders(NOW);

        assertEquals(1, results.size());
        assertEquals(ReleaseStatus.SUCCESS, results.get(0).getStatus());
        verify(memberGrowthService).grantForOrderComplete(order);
        verify(orderRepo).findOneByIdForUpdate(10L);
        verify(transactionManager, times(1)).getTransaction(any(TransactionDefinition.class));
    }

    @Test
    void orderNotYetDueIsRecheckedAndSkipped() {
        OrderEntity order = order(11L, NOW.minusDays(7).plusSeconds(1),
                OrderStatusEnum.COMPLETED, RefundStatusEnum.NONE);
        this.stubSingleCandidate(order);

        List<ReleaseItem> results = service.releaseDueOrders(NOW);

        assertEquals(ReleaseStatus.SKIPPED, results.get(0).getStatus());
        verify(memberGrowthService, never()).grantForOrderComplete(any(OrderEntity.class));
    }

    @ParameterizedTest(name = "status={0}, refundStatus={1}, expected={2}")
    @CsvSource({
            "4,0,true",
            "6,4,true",
            "4,1,false",
            "4,2,false",
            "4,3,false",
            "4,4,false",
            "4,5,false",
            "6,0,false",
            "6,1,false",
            "6,2,false",
            "6,3,false",
            "6,5,false"
    })
    void onlyCompletedWithoutRefundOrRefundRejectedCanRelease(String orderStatus, String refundStatus,
                                                               boolean expected) {
        OrderEntity order = order(12L, NOW.minusDays(8),
                OrderStatusEnum.of(orderStatus), RefundStatusEnum.of(refundStatus));
        this.stubSingleCandidate(order);

        List<ReleaseItem> results = service.releaseDueOrders(NOW);

        assertEquals(expected ? ReleaseStatus.SUCCESS : ReleaseStatus.SKIPPED, results.get(0).getStatus());
        verify(memberGrowthService, times(expected ? 1 : 0)).grantForOrderComplete(order);
    }

    @Test
    void repeatedTaskDoesNotReleaseSameOrderAgain() {
        OrderEntity order = order(13L, NOW.minusDays(8),
                OrderStatusEnum.COMPLETED, RefundStatusEnum.NONE);
        LocalDateTime cutoff = NOW.minusDays(7);
        when(orderRepo.findGrowthReleaseCandidates(eq(cutoff), isNull(), isNull(), eq(MemberGrowthReleaseService.BATCH_SIZE)))
                .thenReturn(Collections.singletonList(order), Collections.emptyList());
        when(orderRepo.findGrowthReleaseCandidates(eq(cutoff), eq(order.getReceiveTime()), eq(order.getId()),
                eq(MemberGrowthReleaseService.BATCH_SIZE))).thenReturn(Collections.emptyList());
        when(orderRepo.findOneByIdForUpdate(order.getId())).thenReturn(order);

        List<ReleaseItem> firstRun = service.releaseDueOrders(NOW);
        List<ReleaseItem> secondRun = service.releaseDueOrders(NOW);

        assertEquals(ReleaseStatus.SUCCESS, firstRun.get(0).getStatus());
        assertEquals(0, secondRun.size());
        verify(memberGrowthService, times(1)).grantForOrderComplete(order);
    }

    @Test
    void staleCandidateStillUsesExistingLedgerIdempotency() {
        OrderEntity order = order(16L, NOW.minusDays(8),
                OrderStatusEnum.COMPLETED, RefundStatusEnum.NONE);
        order.setMemberId(7L);
        MemberEntity member = new MemberEntity();
        member.setId(7L);
        member.setGrowthValue(0L);
        MemberGrowthService growthService = new MemberGrowthService(
                memberRepo, memberLevelRepo, memberGrowthLedgerRepo);
        MemberGrowthReleaseService idempotentService = new MemberGrowthReleaseService(
                orderRepo, growthService, new MemberGrowthProperties(), transactionManager);
        LocalDateTime cutoff = NOW.minusDays(7);
        when(orderRepo.findGrowthReleaseCandidates(eq(cutoff), isNull(), isNull(),
                eq(MemberGrowthReleaseService.BATCH_SIZE))).thenReturn(
                Collections.singletonList(order), Collections.singletonList(order));
        when(orderRepo.findGrowthReleaseCandidates(eq(cutoff), eq(order.getReceiveTime()), eq(order.getId()),
                eq(MemberGrowthReleaseService.BATCH_SIZE))).thenReturn(Collections.emptyList());
        when(orderRepo.findOneByIdForUpdate(order.getId())).thenReturn(order);
        when(memberRepo.findOneByIdForUpdate(7L)).thenReturn(member);
        when(memberGrowthLedgerRepo.existsByBiz("ORDER_COMPLETE", 16L)).thenReturn(false, true);
        when(memberLevelRepo.findEnabledOrderByMinGrowthDesc()).thenReturn(Collections.emptyList());

        idempotentService.releaseDueOrders(NOW);
        idempotentService.releaseDueOrders(NOW);

        assertEquals(10L, member.getGrowthValue());
        verify(memberGrowthLedgerRepo, times(1)).save(any(MemberGrowthLedgerEntity.class));
    }

    @Test
    void failedOrderIsRolledBackAndDoesNotBlockLaterOrders() {
        OrderEntity failed = order(14L, NOW.minusDays(8),
                OrderStatusEnum.COMPLETED, RefundStatusEnum.NONE);
        OrderEntity succeeded = order(15L, NOW.minusDays(8),
                OrderStatusEnum.REFUND, RefundStatusEnum.REJECTED);
        RuntimeException error = new IllegalStateException("ledger unavailable");
        this.stubSingleCandidate(failed, succeeded);
        doThrow(error).when(memberGrowthService).grantForOrderComplete(failed);

        List<ReleaseItem> results = service.releaseDueOrders(NOW);

        assertEquals(2, results.size());
        assertEquals(ReleaseStatus.FAILED, results.get(0).getStatus());
        assertSame(error, results.get(0).getError());
        assertEquals(ReleaseStatus.SUCCESS, results.get(1).getStatus());
        verify(memberGrowthService).grantForOrderComplete(succeeded);
        verify(transactionManager, times(2)).getTransaction(any(TransactionDefinition.class));
        verify(transactionManager, times(1)).rollback(isNull());
        verify(transactionManager, times(1)).commit(isNull());
    }

    @Test
    void candidatePagesAdvanceCursorAndRenewLock() {
        LocalDateTime receiveTime = NOW.minusDays(8);
        OrderEntity first = order(17L, receiveTime, OrderStatusEnum.COMPLETED, RefundStatusEnum.NONE);
        OrderEntity second = order(18L, receiveTime, OrderStatusEnum.COMPLETED, RefundStatusEnum.NONE);
        OrderEntity third = order(19L, NOW.minusDays(7), OrderStatusEnum.REFUND, RefundStatusEnum.REJECTED);
        LocalDateTime cutoff = NOW.minusDays(7);
        when(orderRepo.findGrowthReleaseCandidates(eq(cutoff), isNull(), isNull(),
                eq(MemberGrowthReleaseService.BATCH_SIZE))).thenReturn(Arrays.asList(first, second));
        when(orderRepo.findGrowthReleaseCandidates(eq(cutoff), eq(receiveTime), eq(18L),
                eq(MemberGrowthReleaseService.BATCH_SIZE))).thenReturn(Collections.singletonList(third));
        when(orderRepo.findGrowthReleaseCandidates(eq(cutoff), eq(third.getReceiveTime()), eq(19L),
                eq(MemberGrowthReleaseService.BATCH_SIZE))).thenReturn(Collections.emptyList());
        when(orderRepo.findOneByIdForUpdate(17L)).thenReturn(first);
        when(orderRepo.findOneByIdForUpdate(18L)).thenReturn(second);
        when(orderRepo.findOneByIdForUpdate(19L)).thenReturn(third);
        AtomicInteger renewals = new AtomicInteger();

        List<ReleaseItem> results = service.releaseDueOrders(NOW, renewals::incrementAndGet);

        assertEquals(3, results.size());
        assertEquals(ReleaseStatus.SUCCESS, results.get(2).getStatus());
        assertEquals(3, renewals.get());
        verify(memberGrowthService).grantForOrderComplete(first);
        verify(memberGrowthService).grantForOrderComplete(second);
        verify(memberGrowthService).grantForOrderComplete(third);
    }

    @Test
    void lockLossStopsBeforeScanningAnotherPage() {
        OrderEntity first = order(20L, NOW.minusDays(8), OrderStatusEnum.COMPLETED, RefundStatusEnum.NONE);
        LocalDateTime cutoff = NOW.minusDays(7);
        when(orderRepo.findGrowthReleaseCandidates(eq(cutoff), isNull(), isNull(),
                eq(MemberGrowthReleaseService.BATCH_SIZE))).thenReturn(Collections.singletonList(first));
        when(orderRepo.findOneByIdForUpdate(20L)).thenReturn(first);
        AtomicInteger renewals = new AtomicInteger();
        IllegalStateException lockLost = new IllegalStateException("lock lost");
        Runnable lockRenewer = () -> {
            if (renewals.incrementAndGet() == 2) {
                throw lockLost;
            }
        };

        assertSame(lockLost, assertThrows(IllegalStateException.class,
                () -> service.releaseDueOrders(NOW, lockRenewer)));
        verify(memberGrowthService).grantForOrderComplete(first);
        verify(orderRepo, times(1)).findGrowthReleaseCandidates(eq(cutoff), isNull(), isNull(),
                eq(MemberGrowthReleaseService.BATCH_SIZE));
    }

    private void stubSingleCandidate(OrderEntity... orders) {
        LocalDateTime cutoff = NOW.minusDays(7);
        OrderEntity last = orders[orders.length - 1];
        when(orderRepo.findGrowthReleaseCandidates(eq(cutoff), isNull(), isNull(),
                eq(MemberGrowthReleaseService.BATCH_SIZE))).thenReturn(Arrays.asList(orders));
        when(orderRepo.findGrowthReleaseCandidates(eq(cutoff), eq(last.getReceiveTime()), eq(last.getId()),
                eq(MemberGrowthReleaseService.BATCH_SIZE))).thenReturn(Collections.emptyList());
        for (OrderEntity order : orders) {
            when(orderRepo.findOneByIdForUpdate(order.getId())).thenReturn(order);
        }
    }

    private OrderEntity order(Long id, LocalDateTime receiveTime, OrderStatusEnum status,
                              RefundStatusEnum refundStatus) {
        OrderEntity order = new OrderEntity();
        order.setId(id);
        order.setReceiveTime(receiveTime);
        order.setStatus(status.getValue());
        order.setRefundStatus(refundStatus.getValue());
        order.setFinalAmount(new BigDecimal("10.00"));
        return order;
    }
}
