package com.yeshimin.yeahboot.service;

import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.common.consts.InventoryConsts;
import com.yeshimin.yeahboot.data.domain.dto.InventoryCommand;
import com.yeshimin.yeahboot.data.domain.entity.InventoryLedgerEntity;
import com.yeshimin.yeahboot.data.domain.entity.GroupBuySkuEntity;
import com.yeshimin.yeahboot.data.domain.entity.PointsSkuEntity;
import com.yeshimin.yeahboot.data.domain.entity.ProductSkuEntity;
import com.yeshimin.yeahboot.data.domain.entity.SeckillSkuEntity;
import com.yeshimin.yeahboot.data.domain.vo.InventoryOperationVo;
import com.yeshimin.yeahboot.data.repository.InventoryAuditRepo;
import com.yeshimin.yeahboot.data.repository.InventoryConfigRepo;
import com.yeshimin.yeahboot.data.repository.InventoryLedgerRepo;
import com.yeshimin.yeahboot.data.repository.ProductSkuRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private ProductSkuRepo productSkuRepo;
    @Mock
    private InventoryLedgerRepo inventoryLedgerRepo;
    @Mock
    private InventoryConfigRepo inventoryConfigRepo;
    @Mock
    private InventoryAuditRepo inventoryAuditRepo;
    @InjectMocks
    private InventoryService inventoryService;

    private ProductSkuEntity sku;
    private final Map<String, InventoryLedgerEntity> ledgerByKey = new HashMap<>();

    @BeforeEach
    void setUp() {
        sku = new ProductSkuEntity();
        sku.setId(100L);
        sku.setShopId(30L);
        sku.setSpuId(40L);
        sku.setStock(10);
        sku.setLockedStock(0);

        lenient().when(productSkuRepo.findOneByIdForUpdate(100L)).thenReturn(sku);
        lenient().when(productSkuRepo.getOneById(100L)).thenReturn(sku);
        lenient().when(productSkuRepo.changeStockAndLocked(anyLong(), anyInt(), anyInt())).thenAnswer(invocation -> {
            int availableDelta = invocation.getArgument(1);
            int lockedDelta = invocation.getArgument(2);
            int availableAfter = sku.getStock() + availableDelta;
            int lockedAfter = sku.getLockedStock() + lockedDelta;
            if (availableAfter < 0 || lockedAfter < 0) {
                return false;
            }
            sku.setStock(availableAfter);
            sku.setLockedStock(lockedAfter);
            return true;
        });
        lenient().when(inventoryLedgerRepo.findByKey(anyString()))
                .thenAnswer(invocation -> ledgerByKey.get(invocation.getArgument(0)));
        lenient().when(inventoryLedgerRepo.insert(any(InventoryLedgerEntity.class))).thenAnswer(invocation -> {
            InventoryLedgerEntity ledger = invocation.getArgument(0);
            ledger.setId((long) ledgerByKey.size() + 1);
            ledgerByKey.put(ledger.getIdempotentKey(), ledger);
            return true;
        });
    }

    @Test
    void reserveThenShipMovesAvailableToLockedAndDeductsPhysical() {
        InventoryOperationVo reserved = inventoryService.reserve(100L, 2, "order-1", "reserve-1");
        assertEquals(8, reserved.getAvailableAfter().intValue());
        assertEquals(2, reserved.getLockedAfter().intValue());
        assertEquals(10, reserved.getPhysicalAfter().intValue());
        assertEquals(0, reserved.getDelta().intValue());

        InventoryOperationVo shipped = inventoryService.ship(100L, 2, "order-1", "ship-1");
        assertEquals(8, shipped.getAvailableAfter().intValue());
        assertEquals(0, shipped.getLockedAfter().intValue());
        assertEquals(8, shipped.getPhysicalAfter().intValue());
        assertEquals(-2, shipped.getDelta().intValue());
    }

    @Test
    void cancelReleasesLockedStockWithoutChangingPhysical() {
        inventoryService.reserve(100L, 3, "order-2", "reserve-2");

        InventoryOperationVo cancelled = inventoryService.releaseLocked(100L, 3, "order-2", "cancel-2");

        assertEquals(10, cancelled.getAvailableAfter().intValue());
        assertEquals(0, cancelled.getLockedAfter().intValue());
        assertEquals(10, cancelled.getPhysicalAfter().intValue());
        assertEquals(3, cancelled.getAvailableDelta().intValue());
        assertEquals(-3, cancelled.getLockedDelta().intValue());
    }

    @Test
    void refundAfterShipmentRestocksAvailableAndPhysical() {
        inventoryService.reserve(100L, 2, "order-3", "reserve-3");
        inventoryService.ship(100L, 2, "order-3", "ship-3");

        InventoryOperationVo refunded = inventoryService.refundShipped(100L, 2, "order-3", "refund-3");

        assertEquals(10, refunded.getAvailableAfter().intValue());
        assertEquals(0, refunded.getLockedAfter().intValue());
        assertEquals(10, refunded.getPhysicalAfter().intValue());
        assertEquals(2, refunded.getDelta().intValue());
    }

    @Test
    void duplicateIdempotentKeyDoesNotChangeStockTwice() {
        inventoryService.reserve(100L, 2, "order-4", "same-key");

        InventoryOperationVo replay = inventoryService.reserve(100L, 2, "order-4", "same-key");

        assertTrue(replay.getIdempotentReplay());
        assertEquals(8, sku.getStock().intValue());
        assertEquals(2, sku.getLockedStock().intValue());
        verify(productSkuRepo, times(1)).changeStockAndLocked(anyLong(), anyInt(), anyInt());
        verify(inventoryLedgerRepo, times(1)).insert(any(InventoryLedgerEntity.class));
    }

    @Test
    void duplicateKeyWithDifferentQuantityIsRejected() {
        inventoryService.reserve(100L, 2, "order-4", "same-key");

        assertThrows(BaseException.class, () -> inventoryService.reserve(100L, 3, "order-4", "same-key"));

        assertEquals(8, sku.getStock().intValue());
        verify(productSkuRepo, times(1)).changeStockAndLocked(anyLong(), anyInt(), anyInt());
    }

    @Test
    void duplicateKeyWithDifferentSkuIsRejected() {
        ProductSkuEntity otherSku = new ProductSkuEntity();
        otherSku.setId(101L);
        otherSku.setShopId(30L);
        otherSku.setSpuId(41L);
        otherSku.setStock(10);
        when(productSkuRepo.findOneByIdForUpdate(101L)).thenReturn(otherSku);
        inventoryService.reserve(100L, 2, "order-4", "same-key");

        assertThrows(BaseException.class, () -> inventoryService.reserve(101L, 2, "order-4", "same-key"));

        assertEquals(10, otherSku.getStock().intValue());
        verify(productSkuRepo, times(1)).changeStockAndLocked(anyLong(), anyInt(), anyInt());
    }

    @Test
    void targetReplayRemainsValidAfterOtherStockChanges() {
        InventoryCommand command = InventoryCommand.builder().shopId(30L).skuId(100L).actualPhysical(20)
                .idempotentKey("stocktake-replay").build();
        inventoryService.stocktake(command);
        inventoryService.reserve(100L, 3, "order-later", "reserve-later");

        InventoryOperationVo replay = inventoryService.stocktake(InventoryCommand.builder()
                .shopId(30L).skuId(100L).actualPhysical(20).idempotentKey("stocktake-replay").build());

        assertTrue(replay.getIdempotentReplay());
        assertEquals(17, sku.getStock().intValue());
    }

    @Test
    void targetAvailableReplayRemainsValidAfterOtherStockChanges() {
        inventoryService.adjustAvailableTo(100L, 20, "edit-1", "target-available", InventoryConsts.OPERATOR_MERCHANT);
        inventoryService.reserve(100L, 3, "order-later", "reserve-after-target");

        ProductSkuEntity replay = inventoryService.adjustAvailableTo(100L, 20, "edit-1", "target-available",
                InventoryConsts.OPERATOR_MERCHANT);

        assertEquals(17, replay.getStock().intValue());
        assertEquals(3, replay.getLockedStock().intValue());
        verify(productSkuRepo, times(2)).changeStockAndLocked(anyLong(), anyInt(), anyInt());
        verify(inventoryLedgerRepo, times(2)).insert(any(InventoryLedgerEntity.class));
    }

    @Test
    void stocktakeReplayIgnoresLaterLockedStockValidation() {
        inventoryService.stocktake(InventoryCommand.builder().shopId(30L).skuId(100L).actualPhysical(5)
                .idempotentKey("stocktake-before-lock").build());
        inventoryService.adjustAvailableTo(100L, 20, "edit-after-stocktake", "edit-after-stocktake",
                InventoryConsts.OPERATOR_MERCHANT);
        inventoryService.reserve(100L, 10, "order-after-stocktake", "reserve-after-stocktake");

        InventoryOperationVo replay = inventoryService.stocktake(InventoryCommand.builder()
                .shopId(30L).skuId(100L).actualPhysical(5).idempotentKey("stocktake-before-lock").build());

        assertTrue(replay.getIdempotentReplay());
        assertEquals(10, sku.getStock().intValue());
        assertEquals(10, sku.getLockedStock().intValue());
    }

    @Test
    void skuInitializationRecordsShopAndSpuScope() {
        InventoryOperationVo operation = inventoryService.recordSkuInit(100L, 10, "sku-init", 9L, "9");

        assertEquals(30L, operation.getShopId());
        assertEquals(40L, operation.getSpuId());
        assertEquals(0, operation.getPhysicalBefore().intValue());
        assertEquals(10, operation.getPhysicalAfter().intValue());
        assertEquals(10, sku.getStock().intValue());
    }

    @Test
    void independentPoolAuditUsesBalanceAfterExistingDeduction() {
        SeckillSkuEntity seckill = new SeckillSkuEntity();
        seckill.setId(201L);
        seckill.setShopId(30L);
        seckill.setSpuId(40L);
        seckill.setSkuId(100L);
        seckill.setStock(0);
        when(inventoryAuditRepo.lockSeckillSku(201L)).thenReturn(seckill);

        GroupBuySkuEntity groupBuy = new GroupBuySkuEntity();
        groupBuy.setId(202L);
        groupBuy.setShopId(30L);
        groupBuy.setSpuId(40L);
        groupBuy.setSkuId(100L);
        groupBuy.setStock(0);
        when(inventoryAuditRepo.lockGroupBuySku(202L)).thenReturn(groupBuy);

        PointsSkuEntity points = new PointsSkuEntity();
        points.setId(203L);
        points.setSpuId(40L);
        points.setStock(0);
        when(inventoryAuditRepo.lockPointsSku(203L)).thenReturn(points);

        InventoryOperationVo seckillAudit = inventoryService.auditSeckill(201L, -1,
                InventoryConsts.BIZ_ORDER_RESERVE, "seckill-order", "seckill-audit", InventoryConsts.OPERATOR_SYSTEM);
        InventoryOperationVo groupBuyAudit = inventoryService.auditGroupBuy(202L, -1,
                InventoryConsts.BIZ_ORDER_RESERVE, "group-order", "group-audit", InventoryConsts.OPERATOR_SYSTEM);
        InventoryOperationVo pointsAudit = inventoryService.auditPoints(203L, -1,
                InventoryConsts.BIZ_POINTS_EXCHANGE, "points-order", "points-audit", InventoryConsts.OPERATOR_SYSTEM);

        assertEquals(1, seckillAudit.getPhysicalBefore().intValue());
        assertEquals(0, seckillAudit.getPhysicalAfter().intValue());
        assertEquals(1, groupBuyAudit.getPhysicalBefore().intValue());
        assertEquals(0, groupBuyAudit.getPhysicalAfter().intValue());
        assertEquals(1, pointsAudit.getPhysicalBefore().intValue());
        assertEquals(0, pointsAudit.getPhysicalAfter().intValue());
    }

    @Test
    void independentPoolInitialAuditStartsFromZero() {
        PointsSkuEntity points = new PointsSkuEntity();
        points.setId(203L);
        points.setSpuId(40L);
        points.setStock(5);
        when(inventoryAuditRepo.lockPointsSku(203L)).thenReturn(points);

        InventoryOperationVo operation = inventoryService.auditPoints(203L, 5,
                InventoryConsts.BIZ_SKU_INIT, "203", "points-init", InventoryConsts.OPERATOR_PLATFORM);

        assertEquals(0, operation.getPhysicalBefore().intValue());
        assertEquals(5, operation.getPhysicalAfter().intValue());
    }

    @Test
    void insufficientStockRejectsChangeAndDoesNotAppendLedger() {
        sku.setStock(1);
        when(productSkuRepo.changeStockAndLocked(100L, -2, 2)).thenReturn(false);

        assertThrows(BaseException.class, () -> inventoryService.reserve(100L, 2, "order-5", "reserve-5"));

        verify(inventoryLedgerRepo, never()).insert(any(InventoryLedgerEntity.class));
    }

    @Test
    void stocktakeCannotSetPhysicalBelowLockedStock() {
        sku.setStock(5);
        sku.setLockedStock(4);
        InventoryCommand command = InventoryCommand.builder()
                .shopId(30L)
                .skuId(100L)
                .actualPhysical(3)
                .remark("盘点")
                .idempotentKey("stocktake-1")
                .build();

        assertThrows(BaseException.class, () -> inventoryService.stocktake(command));

        verify(productSkuRepo, never()).changeStockAndLocked(anyLong(), anyInt(), anyInt());
        verify(inventoryLedgerRepo, never()).insert(any(InventoryLedgerEntity.class));
    }

    @Test
    void crossShopOperationIsRejectedBeforeAnyBalanceChange() {
        InventoryCommand command = InventoryCommand.builder()
                .shopId(999L)
                .skuId(100L)
                .bizType(InventoryConsts.BIZ_PURCHASE_IN)
                .quantity(1)
                .idempotentKey("cross-shop")
                .build();

        assertThrows(BaseException.class, () -> inventoryService.adjust(command));

        verify(productSkuRepo, never()).changeStockAndLocked(anyLong(), anyInt(), anyInt());
        verify(inventoryLedgerRepo, never()).insert(any(InventoryLedgerEntity.class));
        assertFalse(ledgerByKey.containsKey("cross-shop"));
    }
}
