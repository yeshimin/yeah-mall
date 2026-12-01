package com.yeshimin.yeahboot.merchant.service;

import com.yeshimin.yeahboot.data.common.enums.OrderStatusEnum;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import com.yeshimin.yeahboot.service.DistributionCommissionService;
import com.yeshimin.yeahboot.service.MemberPointsService;
import com.yeshimin.yeahboot.service.ShopSettlementService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MchOrderServiceConfirmReceiveTest {

    @Mock
    private OrderRepo orderRepo;
    @Mock
    private MemberPointsService memberPointsService;
    @Mock
    private ShopSettlementService shopSettlementService;
    @Mock
    private DistributionCommissionService distributionCommissionService;
    @InjectMocks
    private MchOrderService service;

    @Test
    void merchantConfirmReceiveStillGrantsPointsImmediately() {
        OrderEntity order = new OrderEntity();
        order.setId(20L);
        order.setStatus(OrderStatusEnum.WAIT_RECEIVE.getValue());
        when(orderRepo.getOneById(20L)).thenReturn(order);
        when(orderRepo.completeReceive(eq(20L), any(LocalDateTime.class), eq("商家代签收"))).thenReturn(true);

        service.confirmReceive(20L, "商家代签收");

        assertEquals(OrderStatusEnum.COMPLETED.getValue(), order.getStatus());
        verify(memberPointsService).grantForOrderComplete(order);
        verify(shopSettlementService).recordOrderCompleted(order);
        verify(distributionCommissionService).activateForOrder(order);
    }
}
