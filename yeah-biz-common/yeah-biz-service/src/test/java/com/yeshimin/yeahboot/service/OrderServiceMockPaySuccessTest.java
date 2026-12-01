package com.yeshimin.yeahboot.service;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.yeshimin.yeahboot.data.common.enums.OrderStatusEnum;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import com.yeshimin.yeahboot.data.domain.entity.OrderItemEntity;
import com.yeshimin.yeahboot.data.repository.OrderItemRepo;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpuRepo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceMockPaySuccessTest {

    @Mock
    private OrderRepo orderRepo;
    @Mock
    private OrderItemRepo orderItemRepo;
    @Mock
    private ProductSpuRepo productSpuRepo;
    @Mock
    private InventoryService inventoryService;
    @InjectMocks
    private OrderService orderService;

    @BeforeAll
    static void initEntityMetadata() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        assistant.setCurrentNamespace("OrderServiceMockPaySuccessTest");
        TableInfoHelper.initTableInfo(assistant, OrderEntity.class);
    }

    @Test
    void mockSuccessUsesOriginalAmountValidationStatusCasAndSalesOnlyOnce() {
        OrderEntity waiting = new OrderEntity();
        waiting.setId(1L);
        waiting.setOrderNo("MOCK-ORDER");
        waiting.setStatus(OrderStatusEnum.WAIT_PAY.getValue());
        waiting.setOrderType(Integer.valueOf("1"));
        waiting.setPayAmount(new BigDecimal("0.01"));
        OrderEntity paid = new OrderEntity();
        paid.setId(1L);
        paid.setOrderNo("MOCK-ORDER");
        paid.setStatus(OrderStatusEnum.WAIT_SHIP.getValue());
        paid.setPaySuccessTime(LocalDateTime.now());
        when(orderRepo.findOneByOrderNo("MOCK-ORDER")).thenReturn(waiting, paid);
        when(orderRepo.updateStatus(1L, OrderStatusEnum.WAIT_PAY.getValue(), OrderStatusEnum.WAIT_SHIP.getValue()))
                .thenReturn(true);
        OrderItemEntity item = new OrderItemEntity();
        item.setSpuId(2L);
        item.setQuantity(1);
        when(orderItemRepo.findListByOrderId(1L)).thenReturn(Collections.singletonList(item));
        when(productSpuRepo.increaseSales(2L, 1)).thenReturn(true);

        LocalDateTime payTime = LocalDateTime.now();
        assertTrue(orderService.handlePaySuccess("MOCK-ORDER", "MOCK-TX", 1, "CNY", payTime));
        assertTrue(orderService.handlePaySuccess("MOCK-ORDER", "MOCK-TX", 1, "CNY", payTime));

        verify(productSpuRepo, times(1)).increaseSales(2L, 1);
        verifyNoInteractions(inventoryService);
        ArgumentCaptor<LambdaUpdateWrapper<OrderEntity>> captor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(orderRepo).update(captor.capture());
        String sqlSet = captor.getValue().getSqlSet();
        assertTrue(sqlSet.contains("pay_success_time"));
        assertTrue(sqlSet.contains("wx_transaction_id"));
    }

    @Test
    void wrongAmountAndLostStatusCasDoNotApplyPaymentEffects() {
        OrderEntity order = new OrderEntity();
        order.setId(1L);
        order.setOrderNo("MOCK-ORDER");
        order.setStatus(OrderStatusEnum.WAIT_PAY.getValue());
        order.setOrderType(Integer.valueOf("1"));
        order.setPayAmount(new BigDecimal("0.01"));
        when(orderRepo.findOneByOrderNo("MOCK-ORDER")).thenReturn(order);

        assertFalse(orderService.handlePaySuccess("MOCK-ORDER", "MOCK-TX", 2, "CNY", LocalDateTime.now()));
        when(orderRepo.updateStatus(1L, OrderStatusEnum.WAIT_PAY.getValue(), OrderStatusEnum.WAIT_SHIP.getValue()))
                .thenReturn(false);
        assertTrue(orderService.handlePaySuccess("MOCK-ORDER", "MOCK-TX", 1, "CNY", LocalDateTime.now()));

        verify(orderRepo, never()).update(any(LambdaUpdateWrapper.class));
        verifyNoInteractions(orderItemRepo, inventoryService);
    }
}
