package com.yeshimin.yeahboot.service;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.wechat.pay.java.service.refund.model.Refund;
import com.wechat.pay.java.service.refund.model.Status;
import com.yeshimin.yeahboot.data.common.enums.OrderStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.OrderTypeEnum;
import com.yeshimin.yeahboot.data.domain.entity.GroupBuyOrderEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderRefundEntity;
import com.yeshimin.yeahboot.data.repository.GroupBuyOrderRepo;
import com.yeshimin.yeahboot.data.repository.OrderRefundRepo;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GroupBuyTradeServiceRefundReconcileTest {

    @Mock
    private GroupBuyOrderRepo groupBuyOrderRepo;
    @Mock
    private OrderRepo orderRepo;
    @Mock
    private OrderRefundRepo orderRefundRepo;
    @Mock
    private WxPayService wxPayService;
    @Mock
    private RefundDispatchService refundDispatchService;
    @Mock
    private OrderService orderService;
    @Spy
    @InjectMocks
    private GroupBuyTradeService groupBuyTradeService;

    private OrderEntity order;
    private OrderRefundEntity orderRefund;
    private GroupBuyOrderEntity groupBuyOrder;
    private LambdaQueryChainWrapper<GroupBuyOrderEntity> groupBuyOrderQuery;
    private Refund wxRefund;

    @BeforeEach
    void setUp() {
        PlatformTransactionManager transactionManager = mock(PlatformTransactionManager.class);
        ReflectionTestUtils.setField(groupBuyTradeService, "transactionTemplate", new TransactionTemplate(transactionManager));

        order = new OrderEntity();
        order.setId(1L);
        order.setOrderNo("order-no");
        order.setOrderType(Integer.valueOf(OrderTypeEnum.GROUP_BUY.getValue()));
        order.setStatus(OrderStatusEnum.REFUND.getValue());

        groupBuyOrder = new GroupBuyOrderEntity();
        groupBuyOrder.setId(20L);
        groupBuyOrder.setOrderId(order.getId());
        groupBuyOrder.setOrderNo("group-buy-order-no");

        orderRefund = new OrderRefundEntity();
        orderRefund.setId(10L);
        orderRefund.setOrderId(order.getId());
        orderRefund.setRefundNo("refund-no");
        orderRefund.setTotalAmount(new BigDecimal("0.01"));
        orderRefund.setRefundAmount(new BigDecimal("0.01"));

        wxRefund = mock(Refund.class);
        when(wxRefund.getStatus()).thenReturn(Status.SUCCESS);

        groupBuyOrderQuery = mock(LambdaQueryChainWrapper.class);
        when(groupBuyOrderRepo.lambdaQuery()).thenReturn(groupBuyOrderQuery);
        when(groupBuyOrderQuery.eq(any(), eq(order.getId()))).thenReturn(groupBuyOrderQuery);
        when(groupBuyOrderQuery.one()).thenReturn(groupBuyOrder);
    }

    @Test
    void successfulQueryAppliesCommonAndGroupBuyCompensation() {
        when(orderRefundRepo.findOneById(orderRefund.getId())).thenReturn(orderRefund);
        when(refundDispatchService.claimDue(orderRefund.getId())).thenReturn("token");
        when(orderRepo.findOneById(order.getId())).thenReturn(order);
        when(wxPayService.queryRefundByOutRefundNo(order, orderRefund.getRefundNo())).thenReturn(wxRefund);
        when(orderRefundRepo.updateWxResult(eq(orderRefund.getId()), eq("token"), eq("SUCCESS"),
                any(), isNull(), isNull(), any(), any())).thenReturn(true);
        when(orderRepo.completeRefund(eq(order.getId()), anyString(), any())).thenReturn(true);
        doNothing().when(groupBuyTradeService).handleRefundSuccess(groupBuyOrder.getOrderNo());

        groupBuyTradeService.reconcileRefund(orderRefund.getId());

        verify(orderRepo).completeRefund(eq(order.getId()), anyString(), any());
        verify(orderService).applyRefundSuccessCompensation(order, orderRefund);
        verify(groupBuyTradeService).handleRefundSuccess(groupBuyOrder.getOrderNo());
    }

    @Test
    void staleQueryDoesNotRepeatCompensation() {
        when(orderRefundRepo.findOneById(orderRefund.getId())).thenReturn(orderRefund);
        when(refundDispatchService.claimDue(orderRefund.getId())).thenReturn("token");
        when(orderRepo.findOneById(order.getId())).thenReturn(order);
        when(wxPayService.queryRefundByOutRefundNo(order, orderRefund.getRefundNo())).thenReturn(wxRefund);
        when(orderRefundRepo.updateWxResult(eq(orderRefund.getId()), eq("token"), eq("SUCCESS"),
                any(), isNull(), isNull(), any(), any())).thenReturn(true);
        when(orderRepo.completeRefund(eq(order.getId()), anyString(), any())).thenReturn(false);

        groupBuyTradeService.reconcileRefund(orderRefund.getId());

        verify(orderService, never()).applyRefundSuccessCompensation(any(), any());
        verify(groupBuyTradeService, never()).handleRefundSuccess(anyString());
    }
}
