package com.yeshimin.yeahboot.app.service;

import com.yeshimin.yeahboot.app.common.properties.MockPaymentProperties;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.common.enums.OrderStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.OrderTypeEnum;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import com.yeshimin.yeahboot.service.GroupBuyTradeService;
import com.yeshimin.yeahboot.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MockPaymentServiceTest {

    @Spy
    private MockPaymentProperties properties = new MockPaymentProperties();
    @Mock
    private Environment environment;
    @Mock
    private OrderRepo orderRepo;
    @Mock
    private OrderService orderService;
    @Mock
    private GroupBuyTradeService groupBuyTradeService;
    @Mock
    private AppOrderService appOrderService;
    @Mock
    private MallAppContextService mallAppContextService;
    @InjectMocks
    private MockPaymentService mockPaymentService;

    @BeforeEach
    void enableMockPayment() {
        properties.setEnabled(true);
    }

    private OrderEntity order(String status) {
        OrderEntity order = new OrderEntity();
        order.setId(1L);
        order.setOrderNo("MOCK-ORDER");
        order.setMemberId(7L);
        order.setShopId(9L);
        order.setOrderType(Integer.valueOf("1"));
        order.setPaymentMethod("MOCK");
        order.setStatus(status);
        order.setPayAmount(new BigDecimal("0.01"));
        order.setPayExpireTime(LocalDateTime.now().plusMinutes(5));
        return order;
    }

    @Test
    void onlyExistingDevOrDemoProfilesCanEnableMockPayment() {
        when(environment.getActiveProfiles()).thenReturn(new String[]{"dev"});
        assertTrue(mockPaymentService.isAvailable());
        assertTrue(mockPaymentService.config().isMockPayment());
        when(environment.getActiveProfiles()).thenReturn(new String[]{"demo"});
        assertTrue(mockPaymentService.isAvailable());
        when(environment.getActiveProfiles()).thenReturn(new String[]{"dev", "demo"});
        assertTrue(mockPaymentService.isAvailable());
        when(environment.getActiveProfiles()).thenReturn(new String[]{"mock"});
        assertFalse(mockPaymentService.isAvailable());
        when(environment.getActiveProfiles()).thenReturn(new String[]{"dev", "mock"});
        assertFalse(mockPaymentService.isAvailable());
        when(environment.getActiveProfiles()).thenReturn(new String[]{"dev", "prod"});
        assertFalse(mockPaymentService.isAvailable());
        when(environment.getActiveProfiles()).thenReturn(new String[]{"dev", "production"});
        assertFalse(mockPaymentService.isAvailable());
        when(environment.getActiveProfiles()).thenReturn(new String[]{"prod"});
        assertFalse(mockPaymentService.isAvailable());
        when(environment.getActiveProfiles()).thenReturn(new String[]{});
        assertFalse(mockPaymentService.isAvailable());
        properties.setEnabled(false);
        assertFalse(mockPaymentService.isAvailable());
        assertFalse(mockPaymentService.config().isMockPayment());
    }

    @Test
    void paysOwnedNormalOrderThroughExistingSuccessEntry() {
        when(environment.getActiveProfiles()).thenReturn(new String[]{"dev"});
        OrderEntity order = order(OrderStatusEnum.WAIT_PAY.getValue());
        OrderEntity paid = order(OrderStatusEnum.WAIT_SHIP.getValue());
        paid.setPaySuccessTime(LocalDateTime.now());
        when(orderRepo.findOneByIdForUpdate(1L)).thenReturn(order);
        when(orderRepo.findOneById(1L)).thenReturn(paid);
        when(orderService.handlePaySuccess(eq("MOCK-ORDER"), eq("MOCKMOCK-ORDER"),
                eq(1), eq("CNY"), any())).thenReturn(true);

        assertTrue(mockPaymentService.pay(7L, 1L).isPaySuccess());
        verify(mallAppContextService).checkShopScope(9L);
        verify(orderService).handlePaySuccess(eq("MOCK-ORDER"), anyString(), eq(1), eq("CNY"), any());
    }

    @Test
    void replayReturnsPaidResultWithoutCallingSuccessEntryAgain() {
        when(environment.getActiveProfiles()).thenReturn(new String[]{"dev"});
        OrderEntity paid = order(OrderStatusEnum.WAIT_SHIP.getValue());
        paid.setPaySuccessTime(LocalDateTime.now());
        when(orderRepo.findOneByIdForUpdate(1L)).thenReturn(paid);
        when(orderRepo.findOneById(1L)).thenReturn(paid);

        assertTrue(mockPaymentService.pay(7L, 1L).isPaySuccess());
        verifyNoInteractions(orderService);
    }

    @Test
    void rejectsOtherMemberUnknownOrderTypeClosedOrderAndWrongAmount() {
        when(environment.getActiveProfiles()).thenReturn(new String[]{"dev"});
        OrderEntity order = order(OrderStatusEnum.WAIT_PAY.getValue());
        when(orderRepo.findOneByIdForUpdate(1L)).thenReturn(order);
        assertThrows(BaseException.class, () -> mockPaymentService.pay(8L, 1L));

        order.setOrderType(Integer.valueOf("99"));
        assertThrows(BaseException.class, () -> mockPaymentService.pay(7L, 1L));
        order.setOrderType(Integer.valueOf("1"));
        order.setPayAmount(new BigDecimal("1.00"));
        assertThrows(BaseException.class, () -> mockPaymentService.pay(7L, 1L));
        order.setPayAmount(new BigDecimal("0.01"));
        order.setStatus(OrderStatusEnum.CLOSED.getValue());
        assertThrows(BaseException.class, () -> mockPaymentService.pay(7L, 1L));
        verifyNoInteractions(orderService);
    }

    @Test
    void paysGroupBuyOrderAndRunsParticipationCompensation() {
        when(environment.getActiveProfiles()).thenReturn(new String[]{"dev"});
        OrderEntity order = order(OrderStatusEnum.WAIT_PAY.getValue());
        order.setOrderType(Integer.valueOf(OrderTypeEnum.GROUP_BUY.getValue()));
        OrderEntity waitingGroup = order(OrderStatusEnum.WAIT_GROUP.getValue());
        waitingGroup.setOrderType(order.getOrderType());
        waitingGroup.setPaySuccessTime(LocalDateTime.now());
        when(orderRepo.findOneByIdForUpdate(1L)).thenReturn(order);
        when(orderRepo.findOneById(1L)).thenReturn(waitingGroup);
        when(orderService.handlePaySuccess(anyString(), anyString(), eq(1), eq("CNY"), any())).thenReturn(true);

        assertTrue(mockPaymentService.pay(7L, 1L).isPaySuccess());
        verify(groupBuyTradeService).handleOrderPaid(1L);
        verifyNoInteractions(appOrderService);
    }

    @Test
    void paysSeckillOrderAndMarksPaymentEvent() {
        when(environment.getActiveProfiles()).thenReturn(new String[]{"dev"});
        OrderEntity order = order(OrderStatusEnum.WAIT_PAY.getValue());
        order.setOrderType(Integer.valueOf(OrderTypeEnum.SECKILL.getValue()));
        OrderEntity paid = order(OrderStatusEnum.WAIT_SHIP.getValue());
        paid.setOrderType(order.getOrderType());
        paid.setPaySuccessTime(LocalDateTime.now());
        when(orderRepo.findOneByIdForUpdate(1L)).thenReturn(order);
        when(orderRepo.findOneById(1L)).thenReturn(paid);
        when(orderService.handlePaySuccess(anyString(), anyString(), eq(1), eq("CNY"), any())).thenReturn(true);

        assertTrue(mockPaymentService.pay(7L, 1L).isPaySuccess());
        verify(appOrderService).markSeckillPaySuccess(paid);
        verifyNoInteractions(groupBuyTradeService);
    }

    @Test
    void rejectsExpiredOrderBeforeCallingSuccessEntry() {
        when(environment.getActiveProfiles()).thenReturn(new String[]{"dev"});
        OrderEntity order = order(OrderStatusEnum.WAIT_PAY.getValue());
        order.setPayExpireTime(LocalDateTime.now().minusSeconds(1));
        when(orderRepo.findOneByIdForUpdate(1L)).thenReturn(order);

        assertThrows(BaseException.class, () -> mockPaymentService.pay(7L, 1L));
        verifyNoInteractions(orderService);
    }

    @Test
    void rejectsRealPaymentOrder() {
        when(environment.getActiveProfiles()).thenReturn(new String[]{"dev"});
        OrderEntity order = order(OrderStatusEnum.WAIT_PAY.getValue());
        order.setPaymentMethod("WX_H5");
        when(orderRepo.findOneByIdForUpdate(1L)).thenReturn(order);

        assertThrows(BaseException.class, () -> mockPaymentService.pay(7L, 1L));
        verifyNoInteractions(orderService);
    }

    @Test
    void rejectsWhenMockUnavailable() {
        when(environment.getActiveProfiles()).thenReturn(new String[]{"prod"});
        assertThrows(BaseException.class, () -> mockPaymentService.pay(7L, 1L));
        verifyNoInteractions(orderRepo, orderService);
    }
}
