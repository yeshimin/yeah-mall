package com.yeshimin.yeahboot.app.service;

import com.yeshimin.yeahboot.app.domain.dto.ConfirmReceiveDto;
import com.yeshimin.yeahboot.app.domain.dto.OrderItemDto;
import com.yeshimin.yeahboot.app.domain.dto.OrderSubmitDto;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.common.enums.OrderStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.PaymentMethodEnum;
import com.yeshimin.yeahboot.data.common.enums.SeckillActivityStatusEnum;
import com.yeshimin.yeahboot.data.domain.entity.MemberAddressEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.domain.entity.SeckillActivityEntity;
import com.yeshimin.yeahboot.data.domain.entity.SeckillSessionEntity;
import com.yeshimin.yeahboot.data.domain.entity.SeckillSkuEntity;
import com.yeshimin.yeahboot.data.repository.MemberAddressRepo;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import com.yeshimin.yeahboot.data.repository.SeckillActivityRepo;
import com.yeshimin.yeahboot.data.repository.SeckillSessionRepo;
import com.yeshimin.yeahboot.data.repository.SeckillSkuRepo;
import com.yeshimin.yeahboot.service.DistributionCommissionService;
import com.yeshimin.yeahboot.service.FreightService;
import com.yeshimin.yeahboot.service.InventoryService;
import com.yeshimin.yeahboot.service.MemberPointsService;
import com.yeshimin.yeahboot.service.ShopSettlementService;
import com.yeshimin.yeahboot.service.WxPayInfoVo;
import com.yeshimin.yeahboot.service.WxPayService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppOrderServiceTest {

    @Mock
    private MemberAddressRepo memberAddressRepo;
    @Mock
    private SeckillSkuRepo seckillSkuRepo;
    @Mock
    private SeckillActivityRepo seckillActivityRepo;
    @Mock
    private SeckillSessionRepo seckillSessionRepo;
    @Mock
    private InventoryService inventoryService;
    @Mock
    private OrderRepo orderRepo;
    @Mock
    private MemberPointsService memberPointsService;
    @Mock
    private ShopSettlementService shopSettlementService;
    @Mock
    private DistributionCommissionService distributionCommissionService;
    @Mock
    private MallAppContextService mallAppContextService;
    @Mock
    private WxPayService wxPayService;
    @Mock
    private FreightService freightService;
    @InjectMocks
    private AppOrderService appOrderService;

    @Test
    void expiredSeckillSessionIsRejectedBeforeStockDeduction() {
        LocalDateTime now = LocalDateTime.now();
        MemberAddressEntity address = new MemberAddressEntity();
        address.setMemberId(7L);
        when(memberAddressRepo.findOneById(1L)).thenReturn(address);

        OrderItemDto item = new OrderItemDto();
        item.setSkuId(100L);
        item.setQuantity(1);
        OrderSubmitDto dto = new OrderSubmitDto();
        dto.setAddressId(1L);
        dto.setItems(Collections.singletonList(item));

        SeckillSkuEntity sku = new SeckillSkuEntity();
        sku.setId(100L);
        sku.setActivityId(10L);
        sku.setSessionId(20L);
        sku.setShopId(30L);
        sku.setStock(10);
        when(seckillSkuRepo.findListByIds(Collections.singleton(100L)))
                .thenReturn(Collections.singletonList(sku));

        SeckillActivityEntity activity = new SeckillActivityEntity();
        activity.setId(10L);
        activity.setIsEnabled(true);
        activity.setStatus(SeckillActivityStatusEnum.ACTIVITY_STARTED.getValue());
        activity.setActivityBeginTime(now.minusHours(1));
        activity.setActivityEndTime(now.plusHours(1));
        when(seckillActivityRepo.findOneById(10L)).thenReturn(activity);

        SeckillSessionEntity session = new SeckillSessionEntity();
        session.setId(20L);
        session.setActivityId(10L);
        session.setIsEnabled(true);
        session.setBeginTime(now.minusHours(2));
        session.setEndTime(now.minusHours(1));
        when(seckillSessionRepo.findOneById(20L)).thenReturn(session);

        assertThrows(BaseException.class,
                () -> appOrderService.submitForSeckill(7L, dto, null, null));

        verify(seckillSkuRepo, never()).occurStock(anyLong(), anyInt());
    }

    @Test
    void confirmReceiveStillGrantsPointsImmediately() {
        OrderEntity order = new OrderEntity();
        order.setId(10L);
        order.setMemberId(7L);
        order.setShopId(30L);
        order.setStatus(OrderStatusEnum.WAIT_RECEIVE.getValue());
        ConfirmReceiveDto dto = new ConfirmReceiveDto();
        dto.setOrderId(10L);
        when(orderRepo.findOneById(10L)).thenReturn(order);
        when(orderRepo.completeReceive(eq(10L), any(LocalDateTime.class), eq("已签收"))).thenReturn(true);

        appOrderService.confirmReceive(7L, dto, "已签收");

        assertEquals(OrderStatusEnum.COMPLETED.getValue(), order.getStatus());
        verify(memberPointsService).grantForOrderComplete(order);
        verify(shopSettlementService).recordOrderCompleted(order);
        verify(distributionCommissionService).activateForOrder(order);
    }

    @Test
    void h5PaymentCreatesAndPersistsUrlWithoutJsapiPrepay() {
        OrderEntity order = waitPayOrder(PaymentMethodEnum.WX_H5.getValue());
        when(orderRepo.findOneById(10L)).thenReturn(order);
        when(wxPayService.prepayH5(eq(order), anyString())).thenReturn("https://pay.example.test/h5");
        when(orderRepo.setH5UrlIfAbsent(10L, "https://pay.example.test/h5")).thenReturn(true);

        WxPayInfoVo info = appOrderService.genPayInfo(7L, 10L);

        assertEquals("WX_H5", info.getPaymentMethod());
        assertEquals("H5", info.getTradeType());
        assertEquals("https://pay.example.test/h5", info.getH5Url());
        assertFalse(info.isMockPayment());
        verify(wxPayService, never()).prepay(any(), anyString());
        verify(orderRepo, never()).setPrepayIdIfAbsent(anyLong(), anyString());
    }

    @Test
    void h5PaymentReusesStoredUrl() {
        OrderEntity order = waitPayOrder(PaymentMethodEnum.WX_H5.getValue());
        order.setWxH5Url("https://pay.example.test/stored");
        when(orderRepo.findOneById(10L)).thenReturn(order);

        WxPayInfoVo info = appOrderService.genPayInfo(7L, 10L);

        assertEquals("https://pay.example.test/stored", info.getH5Url());
        verifyNoInteractions(wxPayService);
    }

    @Test
    void mockPaymentInfoNeverCallsWechat() {
        OrderEntity order = waitPayOrder(PaymentMethodEnum.MOCK.getValue());
        when(orderRepo.findOneById(10L)).thenReturn(order);

        WxPayInfoVo info = appOrderService.genPayInfo(7L, 10L);

        assertTrue(info.isMockPayment());
        assertEquals("MOCK", info.getTradeType());
        verifyNoInteractions(wxPayService);
    }

    @Test
    void h5PayResultQueriesWechatWithoutJsapiPrepayId() {
        OrderEntity order = waitPayOrder(PaymentMethodEnum.WX_H5.getValue());
        order.setWxH5Url("https://pay.example.test/h5");
        when(orderRepo.findOneById(10L)).thenReturn(order);
        when(wxPayService.queryOrderByOutTradeNo(order)).thenReturn(null);

        assertFalse(Boolean.TRUE.equals(appOrderService.queryPayResult(7L, 10L).getPaySuccess()));

        verify(wxPayService).queryOrderByOutTradeNo(order);
    }

    @Test
    void mockPayResultDoesNotQueryWechat() {
        OrderEntity order = waitPayOrder(PaymentMethodEnum.MOCK.getValue());
        when(orderRepo.findOneById(10L)).thenReturn(order);

        assertFalse(Boolean.TRUE.equals(appOrderService.queryPayResult(7L, 10L).getPaySuccess()));

        verifyNoInteractions(wxPayService);
    }

    private OrderEntity waitPayOrder(String paymentMethod) {
        OrderEntity order = new OrderEntity();
        order.setId(10L);
        order.setMemberId(7L);
        order.setShopId(30L);
        order.setOrderType(1);
        order.setStatus(OrderStatusEnum.WAIT_PAY.getValue());
        order.setPaymentMethod(paymentMethod);
        order.setPayExpireTime(LocalDateTime.now().plusMinutes(10));
        return order;
    }
}
