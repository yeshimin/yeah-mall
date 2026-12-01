package com.yeshimin.yeahboot.service;

import com.yeshimin.yeahboot.common.service.IdService;
import com.yeshimin.yeahboot.data.common.enums.DistributionCommissionStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.DistributionCommissionTypeEnum;
import com.yeshimin.yeahboot.data.common.enums.DistributionEventTypeEnum;
import com.yeshimin.yeahboot.data.common.enums.DistributionPayoutStatusEnum;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionCommissionEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionEventEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPayoutEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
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
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DistributionCommissionServiceTest {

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
    void demoFullRefundCancelsEntireCommission() {
        OrderEntity order = order(new BigDecimal("100.00"));
        OrderRefundEntity refund = refund(new BigDecimal("0.01"), new BigDecimal("0.01"));
        MchDistributionCommissionEntity commission = commission(
                DistributionCommissionStatusEnum.PENDING.getValue(),
                new BigDecimal("100.00"), new BigDecimal("10.00"), null);
        stubRefundLocks(order, commission);
        stubRefundEventExists();

        service.adjustForRefund(order, refund);

        verify(commission).setStatus(DistributionCommissionStatusEnum.CANCELED.getValue());
        verify(commission).setBaseAmount(BigDecimal.ZERO);
        verify(commission).setAmount(BigDecimal.ZERO);
        verify(commission).updateById();
    }

    @Test
    void partialRefundKeepsProportionalCommission() {
        OrderEntity order = order(new BigDecimal("100.00"));
        OrderRefundEntity refund = refund(new BigDecimal("100.00"), new BigDecimal("25.00"));
        MchDistributionCommissionEntity commission = commission(
                DistributionCommissionStatusEnum.PENDING.getValue(),
                new BigDecimal("100.00"), new BigDecimal("10.00"), null);
        stubRefundLocks(order, commission);
        stubRefundEventExists();

        service.adjustForRefund(order, refund);

        verify(commission).setBaseAmount(new BigDecimal("75.00"));
        verify(commission).setAmount(new BigDecimal("7.50"));
        verify(commission, never()).setStatus(DistributionCommissionStatusEnum.CANCELED.getValue());
        verify(commission).updateById();
    }

    @Test
    void refundCancelsPayingPayoutBeforeReducingCommission() {
        OrderEntity order = order(new BigDecimal("100.00"));
        OrderRefundEntity refund = refund(new BigDecimal("0.01"), new BigDecimal("0.01"));
        MchDistributionCommissionEntity current = commission(
                DistributionCommissionStatusEnum.PAYING.getValue(),
                new BigDecimal("100.00"), new BigDecimal("10.00"), 30L);
        MchDistributionCommissionEntity sibling = commission(
                DistributionCommissionStatusEnum.PAYING.getValue(),
                new BigDecimal("50.00"), new BigDecimal("5.00"), 30L);
        sibling.setId(2L);
        MchDistributionPayoutEntity payout = spy(new MchDistributionPayoutEntity());
        payout.setId(30L);
        payout.setStatus(DistributionPayoutStatusEnum.PENDING.getValue());
        doReturn(true).when(payout).updateById();
        stubRefundLocks(order, current, sibling);
        when(payoutRepo.findOneByIdForUpdate(30L)).thenReturn(payout);
        stubRefundEventExists();

        service.adjustForRefund(order, refund);

        verify(payout).setStatus(DistributionPayoutStatusEnum.CANCELED.getValue());
        verify(payout).updateById();
        verify(sibling).setStatus(DistributionCommissionStatusEnum.PENDING.getValue());
        verify(sibling).setPayoutId(null);
        verify(current).setStatus(DistributionCommissionStatusEnum.CANCELED.getValue());
        verify(current).setAmount(BigDecimal.ZERO);
    }

    @Test
    void confirmPayoutLocksCommissionsBeforePayoutRow() {
        MchDistributionPayoutEntity snapshot = mock(MchDistributionPayoutEntity.class);
        when(snapshot.getShopId()).thenReturn(1L);
        when(snapshot.getPromoterMemberId()).thenReturn(2L);
        when(payoutRepo.findOneById(30L)).thenReturn(snapshot);
        MchDistributionCommissionEntity commission = commission(
                DistributionCommissionStatusEnum.PAYING.getValue(),
                new BigDecimal("100.00"), new BigDecimal("10.00"), 30L);
        when(commissionRepo.listByPromoterForUpdate(1L, 2L))
                .thenReturn(Collections.singletonList(commission));
        MchDistributionPayoutEntity locked = spy(new MchDistributionPayoutEntity());
        locked.setId(30L);
        locked.setShopId(1L);
        locked.setStatus(DistributionPayoutStatusEnum.PENDING.getValue());
        locked.setRemark("");
        doReturn(true).when(locked).updateById();
        when(payoutRepo.findOneByIdForUpdate(30L)).thenReturn(locked);

        service.confirmPayout(1L, 30L, "transaction", "proof", "remark");

        org.mockito.InOrder order = inOrder(commissionRepo, payoutRepo);
        order.verify(commissionRepo).listByPromoterForUpdate(1L, 2L);
        order.verify(payoutRepo).findOneByIdForUpdate(30L);
        verify(commission).setStatus(DistributionCommissionStatusEnum.SETTLED.getValue());
        verify(commission).updateById();
    }

    private void stubRefundLocks(OrderEntity order, MchDistributionCommissionEntity... commissions) {
        when(commissionRepo.listByOrderIdAndType(eq(order.getId()), any())).thenReturn(Arrays.asList(commissions));
        when(commissionRepo.listByPromoterForUpdate(eq(order.getShopId()), eq(2L)))
                .thenReturn(Arrays.asList(commissions));
    }

    private void stubRefundEventExists() {
        MchDistributionEventEntity event = mock(MchDistributionEventEntity.class);
        when(event.getEventType()).thenReturn(DistributionEventTypeEnum.REFUND.getValue());
        when(eventRepo.listByOrderId(any())).thenReturn(Collections.singletonList(event));
    }

    private OrderEntity order(BigDecimal finalAmount) {
        OrderEntity order = new OrderEntity();
        order.setId(1L);
        order.setShopId(1L);
        order.setMchId(1L);
        order.setMemberId(3L);
        order.setOrderNo("order-no");
        order.setFinalAmount(finalAmount);
        return order;
    }

    private OrderRefundEntity refund(BigDecimal totalAmount, BigDecimal refundAmount) {
        OrderRefundEntity refund = new OrderRefundEntity();
        refund.setTotalAmount(totalAmount);
        refund.setRefundAmount(refundAmount);
        return refund;
    }

    private MchDistributionCommissionEntity commission(String status, BigDecimal base,
                                                         BigDecimal amount, Long payoutId) {
        MchDistributionCommissionEntity commission = spy(new MchDistributionCommissionEntity());
        commission.setId(1L);
        commission.setOrderId(1L);
        commission.setCommissionType(
                Integer.valueOf(DistributionCommissionTypeEnum.NORMAL.getValue()));
        commission.setPromoterMemberId(2L);
        commission.setStatus(status);
        commission.setBaseAmount(base);
        commission.setAmount(amount);
        commission.setPayoutId(payoutId);
        doReturn(true).when(commission).updateById();
        return commission;
    }
}
