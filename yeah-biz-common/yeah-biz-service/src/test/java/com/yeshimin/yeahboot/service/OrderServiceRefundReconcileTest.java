package com.yeshimin.yeahboot.service;

import com.wechat.pay.java.service.refund.model.Refund;
import com.wechat.pay.java.service.refund.model.Status;
import com.yeshimin.yeahboot.common.service.CacheService;
import com.yeshimin.yeahboot.data.common.consts.BizConsts;
import com.yeshimin.yeahboot.data.common.enums.OrderStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.OrderTypeEnum;
import com.yeshimin.yeahboot.data.common.enums.RefundTypeEnum;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderItemEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderRefundEntity;
import com.yeshimin.yeahboot.data.domain.entity.SeckillSkuEntity;
import com.yeshimin.yeahboot.data.repository.OrderCouponRepo;
import com.yeshimin.yeahboot.data.repository.OrderItemRepo;
import com.yeshimin.yeahboot.data.repository.OrderRefundRepo;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import com.yeshimin.yeahboot.data.repository.SeckillSkuRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceRefundReconcileTest {

    @Mock
    private OrderRepo orderRepo;
    @Mock
    private OrderRefundRepo orderRefundRepo;
    @Mock
    private OrderCouponRepo orderCouponRepo;
    @Mock
    private OrderItemRepo orderItemRepo;
    @Mock
    private SeckillSkuRepo seckillSkuRepo;
    @Mock
    private InventoryService inventoryService;
    @Mock
    private CacheService cacheService;
    @Mock
    private WxPayService wxPayService;
    @Mock
    private RefundDispatchService refundDispatchService;
    @Mock
    private MemberPointsService memberPointsService;
    @Mock
    private ShopSettlementService shopSettlementService;
    @Mock
    private DistributionCommissionService distributionCommissionService;
    @InjectMocks
    private OrderService orderService;

    private OrderEntity order;
    private OrderRefundEntity orderRefund;
    private Refund wxRefund;

    @BeforeEach
    void setUp() {
        PlatformTransactionManager transactionManager = mock(PlatformTransactionManager.class);
        ReflectionTestUtils.setField(orderService, "transactionTemplate", new TransactionTemplate(transactionManager));

        order = new OrderEntity();
        order.setId(1L);
        order.setOrderNo("order-no");
        order.setOrderType(Integer.valueOf(OrderTypeEnum.NORMAL.getValue()));
        order.setStatus(OrderStatusEnum.REFUND.getValue());
        order.setShipTime(LocalDateTime.now());

        orderRefund = new OrderRefundEntity();
        orderRefund.setId(10L);
        orderRefund.setOrderId(order.getId());
        orderRefund.setRefundNo("refund-no");
        orderRefund.setTotalAmount(new BigDecimal("0.01"));
        orderRefund.setRefundAmount(new BigDecimal("0.01"));

        wxRefund = mock(Refund.class);
        lenient().when(wxRefund.getStatus()).thenReturn(Status.SUCCESS);
    }

    @Test
    void successfulQueryAppliesAllCompensation() {
        when(orderRefundRepo.findOneById(orderRefund.getId())).thenReturn(orderRefund);
        when(orderRepo.findOneById(order.getId())).thenReturn(order);
        when(refundDispatchService.claimDue(orderRefund.getId())).thenReturn("token");
        when(wxPayService.queryRefundByOutRefundNo(order, orderRefund.getRefundNo())).thenReturn(wxRefund);
        when(orderRefundRepo.updateWxResult(eq(orderRefund.getId()), eq("token"), eq("SUCCESS"),
                any(), isNull(), isNull(), any(), any())).thenReturn(true);
        when(orderRepo.completeRefund(eq(order.getId()), anyString(), any())).thenReturn(true);

        orderService.reconcileRefund(orderRefund.getId());

        verify(orderRepo).completeRefund(eq(order.getId()), anyString(), any());
        verify(orderCouponRepo).findOneByOrderId(order.getId());
        verify(memberPointsService).reverseForOrderRefund(order);
        verify(shopSettlementService).recordRefundCompleted(order, orderRefund);
        verify(distributionCommissionService).adjustForRefund(order, orderRefund);
    }

    @Test
    void staleQueryDoesNotRepeatCompensation() {
        when(orderRefundRepo.findOneById(orderRefund.getId())).thenReturn(orderRefund);
        when(orderRepo.findOneById(order.getId())).thenReturn(order);
        when(refundDispatchService.claimDue(orderRefund.getId())).thenReturn("token");
        when(wxPayService.queryRefundByOutRefundNo(order, orderRefund.getRefundNo())).thenReturn(wxRefund);
        when(orderRefundRepo.updateWxResult(eq(orderRefund.getId()), eq("token"), eq("SUCCESS"),
                any(), isNull(), isNull(), any(), any())).thenReturn(true);
        when(orderRepo.completeRefund(eq(order.getId()), anyString(), any())).thenReturn(false);

        orderService.reconcileRefund(orderRefund.getId());

        verify(orderCouponRepo, never()).findOneByOrderId(any());
        verify(memberPointsService, never()).reverseForOrderRefund(any());
        verify(shopSettlementService, never()).recordRefundCompleted(any(), any());
        verify(distributionCommissionService, never()).adjustForRefund(any(), any());
    }

    @Test
    void returnedRefundRestocksShippedOrderAfterReceive() {
        order.setRefundType(RefundTypeEnum.RETURN_REFUND.getIntValue());
        order.setReturnReceiveTime(LocalDateTime.now());
        OrderItemEntity item = new OrderItemEntity();
        item.setSkuId(100L);
        item.setQuantity(2);
        when(orderItemRepo.findListByOrderId(order.getId())).thenReturn(Collections.singletonList(item));

        orderService.applyRefundSuccessCompensation(order, orderRefund);

        verify(inventoryService).refundShipped(eq(100L), eq(2), eq(order.getOrderNo()), anyString());
        verifyNoInteractions(seckillSkuRepo, cacheService);
    }

    @Test
    void shippedOnlyRefundDoesNotRestock() {
        order.setRefundType(RefundTypeEnum.REFUND_ONLY.getIntValue());
        order.setReturnReceiveTime(LocalDateTime.now());

        orderService.applyRefundSuccessCompensation(order, orderRefund);

        verifyNoInteractions(orderItemRepo, inventoryService, seckillSkuRepo, cacheService);
    }

    @Test
    void seckillRefundRestocksDatabaseAndReleasesRedisCacheOnce() {
        order.setOrderType(OrderTypeEnum.SECKILL.getIntValue());
        order.setMemberId(7L);
        order.setShipTime(null);
        OrderItemEntity item = new OrderItemEntity();
        item.setSkuId(100L);
        item.setQuantity(1);
        when(orderItemRepo.findListByOrderId(order.getId())).thenReturn(Collections.singletonList(item));

        SeckillSkuEntity seckillSku = new SeckillSkuEntity();
        seckillSku.setId(100L);
        seckillSku.setSeckillSpuId(200L);
        when(seckillSkuRepo.findOneById(100L)).thenReturn(seckillSku);
        String eventKey = String.format(BizConsts.SECKILL_EVENT_KEY, 100L, 7L);
        when(cacheService.get(eventKey)).thenReturn("{\"attemptId\":\"attempt-1\"}");

        orderService.applyRefundSuccessCompensation(order, orderRefund);

        verify(seckillSkuRepo).increaseStock(100L, 1);
        verify(inventoryService).auditSeckill(eq(100L), eq(1), anyString(), eq(order.getOrderNo()),
                anyString(), anyString());
        verify(cacheService).delete(eventKey);
        verify(cacheService).removeMember(String.format(BizConsts.SECKILL_QUOTA_KEY, 100L), "7");
        verify(cacheService).removeMember(String.format(BizConsts.SECKILL_ORDER_KEY, 100L), "attempt-1");
        verify(cacheService).removeMember(String.format(BizConsts.SECKILL_SPU_QUOTA_KEY, 200L), "7");
        verify(cacheService).increase(String.format(BizConsts.SECKILL_STOCK_KEY, 100L));
    }
}
