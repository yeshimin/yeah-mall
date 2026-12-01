package com.yeshimin.yeahboot.service;

import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.conditions.update.LambdaUpdateChainWrapper;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.common.enums.GroupBuyGroupStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.GroupBuyOrderStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.OrderStatusEnum;
import com.yeshimin.yeahboot.data.domain.entity.GroupBuyGroupEntity;
import com.yeshimin.yeahboot.data.domain.entity.GroupBuyOrderEntity;
import com.yeshimin.yeahboot.data.domain.entity.GroupBuySkuEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.repository.GroupBuyGroupRepo;
import com.yeshimin.yeahboot.data.repository.GroupBuyOrderRepo;
import com.yeshimin.yeahboot.data.repository.GroupBuySkuRepo;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GroupBuyTradeServiceStateTest {

    @Mock
    private GroupBuyOrderRepo groupBuyOrderRepo;
    @Mock
    private GroupBuyGroupRepo groupBuyGroupRepo;
    @Mock
    private GroupBuySkuRepo groupBuySkuRepo;
    @Mock
    private OrderRepo orderRepo;
    @Mock
    private InventoryService inventoryService;
    @InjectMocks
    private GroupBuyTradeService service;

    private LambdaQueryChainWrapper<GroupBuyOrderEntity> orderQuery;
    private LambdaUpdateChainWrapper<GroupBuyOrderEntity> orderUpdate;

    @BeforeEach
    void setUp() {
        orderQuery = mock(LambdaQueryChainWrapper.class, RETURNS_SELF);
        orderUpdate = mock(LambdaUpdateChainWrapper.class, RETURNS_SELF);
        when(groupBuyOrderRepo.lambdaQuery()).thenReturn(orderQuery);
        when(groupBuyOrderRepo.lambdaUpdate()).thenReturn(orderUpdate);
    }

    @Test
    void manualRefundMarksPaidParticipationAsRefunding() {
        GroupBuyOrderEntity groupBuyOrder = participation(GroupBuyOrderStatusEnum.PAID.getValue());
        when(orderQuery.one()).thenReturn(groupBuyOrder);
        when(orderUpdate.update()).thenReturn(true);

        service.markRefunding(1L);

        verify(orderUpdate).set(any(), eq(GroupBuyOrderStatusEnum.REFUNDING.getValue()));
        verify(orderUpdate).update();
    }

    @Test
    void manualRefundRejectsClosedParticipation() {
        GroupBuyOrderEntity groupBuyOrder = participation(GroupBuyOrderStatusEnum.CLOSED.getValue());
        when(orderQuery.one()).thenReturn(groupBuyOrder, groupBuyOrder);
        when(orderUpdate.update()).thenReturn(false);

        assertThrows(BaseException.class, () -> service.markRefunding(1L));
    }

    @Test
    void closeCasFailureDoesNotReleaseReservedSeat() {
        GroupBuyOrderEntity groupBuyOrder = participation(GroupBuyOrderStatusEnum.WAIT_PAY.getValue());
        groupBuyOrder.setIsLeader(false);
        groupBuyOrder.setGroupId(10L);
        when(orderQuery.one()).thenReturn(groupBuyOrder);
        when(orderUpdate.update()).thenReturn(false);

        service.handleOrderClosed(1L);

        verifyNoInteractions(groupBuyGroupRepo);
    }

    @Test
    void closeCasSuccessReleasesReservedSeat() {
        GroupBuyOrderEntity groupBuyOrder = participation(GroupBuyOrderStatusEnum.WAIT_PAY.getValue());
        groupBuyOrder.setIsLeader(false);
        groupBuyOrder.setGroupId(10L);
        when(orderQuery.one()).thenReturn(groupBuyOrder);
        when(orderUpdate.update()).thenReturn(true);

        service.handleOrderClosed(1L);

        verify(groupBuyGroupRepo).decreaseReservedMemberCountIfForming(
                10L, GroupBuyGroupStatusEnum.FORMING.getValue());
    }

    @Test
    void refundSuccessLocksGroupBuySkuBeforeRestoringStock() {
        GroupBuyOrderEntity groupBuyOrder = participation(GroupBuyOrderStatusEnum.REFUNDING.getValue());
        groupBuyOrder.setOrderNo("order-no");
        groupBuyOrder.setGroupId(10L);
        groupBuyOrder.setGroupBuySkuId(20L);
        when(orderQuery.one()).thenReturn(groupBuyOrder);
        when(orderUpdate.update()).thenReturn(true);
        when(groupBuyGroupRepo.decreaseMemberCountAfterRefund(10L)).thenReturn(true);
        OrderEntity order = new OrderEntity();
        order.setId(1L);
        when(orderRepo.findOneById(1L)).thenReturn(order);
        GroupBuySkuEntity sku = new GroupBuySkuEntity();
        sku.setId(20L);
        sku.setSkuId(30L);
        sku.setIsStockReserved(true);
        when(groupBuySkuRepo.findOneByIdForUpdate(20L)).thenReturn(sku);

        service.handleRefundSuccess("order-no");

        verify(groupBuySkuRepo).findOneByIdForUpdate(20L);
        verify(groupBuySkuRepo).increaseStock(20L, 1);
        verify(inventoryService).auditGroupBuy(eq(20L), eq(1), anyString(), eq("order-no"),
                anyString(), anyString());
        verify(groupBuySkuRepo, never()).findOneById(any());
        verify(groupBuyGroupRepo).decreaseMemberCountAfterRefund(10L);
    }

    @Test
    void successfulGroupCompletionImmediatelyMovesPaidOrdersToWaitShip() {
        GroupBuyOrderEntity groupBuyOrder = participation(GroupBuyOrderStatusEnum.WAIT_PAY.getValue());
        groupBuyOrder.setIsLeader(false);
        groupBuyOrder.setGroupId(10L);
        when(orderQuery.one()).thenReturn(groupBuyOrder);
        when(orderUpdate.update()).thenReturn(true);

        GroupBuyGroupEntity group = new GroupBuyGroupEntity();
        group.setId(10L);
        group.setStatus(GroupBuyGroupStatusEnum.FORMING.getValue());
        group.setMemberCount(2);
        group.setMinPeople(2);
        when(groupBuyGroupRepo.increaseMemberCountIfForming(10L, GroupBuyGroupStatusEnum.FORMING.getValue()))
                .thenReturn(true);
        when(groupBuyGroupRepo.findOneByIdForUpdate(10L)).thenReturn(group);
        doReturn(group).when(groupBuyGroupRepo).getOneById(10L, "拼团记录不存在");
        LambdaUpdateChainWrapper<GroupBuyGroupEntity> groupUpdate =
                mock(LambdaUpdateChainWrapper.class, RETURNS_SELF);
        when(groupBuyGroupRepo.lambdaUpdate()).thenReturn(groupUpdate);
        when(groupUpdate.update()).thenReturn(true);

        GroupBuyOrderEntity paidOrder = participation(GroupBuyOrderStatusEnum.PAID.getValue());
        paidOrder.setOrderId(1L);
        when(orderQuery.list()).thenReturn(Collections.singletonList(paidOrder));

        service.handleOrderPaid(1L);

        verify(groupUpdate).set(any(), eq(GroupBuyGroupStatusEnum.SUCCESS.getValue()));
        verify(orderRepo).updateStatus(1L, OrderStatusEnum.WAIT_GROUP.getValue(),
                OrderStatusEnum.WAIT_SHIP.getValue());
    }

    @Test
    void refundSuccessCasFailureDoesNotDecreaseMembers() {
        GroupBuyOrderEntity groupBuyOrder = participation(GroupBuyOrderStatusEnum.REFUNDING.getValue());
        groupBuyOrder.setGroupId(10L);
        when(orderQuery.one()).thenReturn(groupBuyOrder);
        when(orderUpdate.update()).thenReturn(false);

        service.handleRefundSuccess("order-no");

        verify(groupBuyGroupRepo, never()).decreaseMemberCountAfterRefund(any());
    }

    @Test
    void refundSuccessDecreasesMembersOnlyOnce() {
        GroupBuyOrderEntity groupBuyOrder = participation(GroupBuyOrderStatusEnum.REFUNDING.getValue());
        groupBuyOrder.setGroupId(10L);
        when(orderQuery.one()).thenReturn(groupBuyOrder);
        when(orderUpdate.update()).thenReturn(true, false);
        when(groupBuyGroupRepo.decreaseMemberCountAfterRefund(10L)).thenReturn(true);
        OrderEntity order = new OrderEntity();
        order.setId(1L);
        order.setShipTime(LocalDateTime.now());
        when(orderRepo.findOneById(1L)).thenReturn(order);

        service.handleRefundSuccess("order-no");
        service.handleRefundSuccess("order-no");

        verify(groupBuyGroupRepo, times(1)).decreaseMemberCountAfterRefund(10L);
    }

    private GroupBuyOrderEntity participation(String status) {
        GroupBuyOrderEntity groupBuyOrder = new GroupBuyOrderEntity();
        groupBuyOrder.setId(2L);
        groupBuyOrder.setOrderId(1L);
        groupBuyOrder.setStatus(status);
        return groupBuyOrder;
    }
}
