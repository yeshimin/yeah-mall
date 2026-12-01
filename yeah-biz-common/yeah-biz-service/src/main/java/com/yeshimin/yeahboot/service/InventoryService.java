package com.yeshimin.yeahboot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.common.consts.InventoryConsts;
import com.yeshimin.yeahboot.data.domain.dto.InventoryCommand;
import com.yeshimin.yeahboot.data.domain.dto.InventoryLedgerQueryDto;
import com.yeshimin.yeahboot.data.domain.dto.InventoryShopQueryDto;
import com.yeshimin.yeahboot.data.domain.dto.InventorySkuQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.GroupBuySkuEntity;
import com.yeshimin.yeahboot.data.domain.entity.InventoryLedgerEntity;
import com.yeshimin.yeahboot.data.domain.entity.PointsSkuEntity;
import com.yeshimin.yeahboot.data.domain.entity.ProductSkuEntity;
import com.yeshimin.yeahboot.data.domain.entity.SeckillSkuEntity;
import com.yeshimin.yeahboot.data.domain.vo.InventoryLedgerVo;
import com.yeshimin.yeahboot.data.domain.vo.InventoryOperationVo;
import com.yeshimin.yeahboot.data.domain.vo.InventoryShopSummaryVo;
import com.yeshimin.yeahboot.data.domain.vo.InventorySkuVo;
import com.yeshimin.yeahboot.data.domain.vo.InventoryStatsVo;
import com.yeshimin.yeahboot.data.repository.InventoryAuditRepo;
import com.yeshimin.yeahboot.data.repository.InventoryConfigRepo;
import com.yeshimin.yeahboot.data.repository.InventoryLedgerRepo;
import com.yeshimin.yeahboot.data.repository.ProductSkuRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Objects;

/**
 * 普通库存的唯一余额变更入口。所有变更和流水追加处于调用方开启的同一事务。
 */
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final ProductSkuRepo productSkuRepo;
    private final InventoryLedgerRepo inventoryLedgerRepo;
    private final InventoryConfigRepo inventoryConfigRepo;
    private final InventoryAuditRepo inventoryAuditRepo;

    /**
     * 下单占用：可售转锁定，账面不变。
     */
    @Transactional(rollbackFor = Exception.class)
    public InventoryOperationVo reserve(Long skuId, int quantity, String bizNo, String idempotentKey) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("占用数量必须大于0");
        }
        return this.applySource(InventoryCommand.builder()
                .skuId(skuId)
                .bizType(InventoryConsts.BIZ_ORDER_RESERVE)
                .bizNo(bizNo)
                .idempotentKey(idempotentKey)
                .availableDelta(-quantity)
                .lockedDelta(quantity)
                .operatorType(InventoryConsts.OPERATOR_SYSTEM)
                .operatorName(InventoryConsts.OPERATOR_SYSTEM)
                .build());
    }

    /**
     * 发货前取消或退款：锁定回补到可售，账面不变。
     */
    @Transactional(rollbackFor = Exception.class)
    public InventoryOperationVo releaseLocked(Long skuId, int quantity, String bizNo, String idempotentKey) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("释放数量必须大于0");
        }
        return this.applySource(InventoryCommand.builder()
                .skuId(skuId)
                .bizType(InventoryConsts.BIZ_ORDER_CANCEL)
                .bizNo(bizNo)
                .idempotentKey(idempotentKey)
                .availableDelta(quantity)
                .lockedDelta(-quantity)
                .operatorType(InventoryConsts.OPERATOR_SYSTEM)
                .operatorName(InventoryConsts.OPERATOR_SYSTEM)
                .build());
    }

    /**
     * 发货：扣锁定和账面。
     */
    @Transactional(rollbackFor = Exception.class)
    public InventoryOperationVo ship(Long skuId, int quantity, String bizNo, String idempotentKey) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("发货数量必须大于0");
        }
        return this.applySource(InventoryCommand.builder()
                .skuId(skuId)
                .bizType(InventoryConsts.BIZ_ORDER_SHIP)
                .bizNo(bizNo)
                .idempotentKey(idempotentKey)
                .lockedDelta(-quantity)
                .operatorType(InventoryConsts.OPERATOR_MERCHANT)
                .operatorName(InventoryConsts.OPERATOR_MERCHANT)
                .build());
    }

    /**
     * 已发货后退款：回补可售和账面，不改变锁定。
     */
    @Transactional(rollbackFor = Exception.class)
    public InventoryOperationVo refundShipped(Long skuId, int quantity, String bizNo, String idempotentKey) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("回补数量必须大于0");
        }
        return this.applySource(InventoryCommand.builder()
                .skuId(skuId)
                .bizType(InventoryConsts.BIZ_REFUND_RESTOCK)
                .bizNo(bizNo)
                .idempotentKey(idempotentKey)
                .availableDelta(quantity)
                .operatorType(InventoryConsts.OPERATOR_SYSTEM)
                .operatorName(InventoryConsts.OPERATOR_SYSTEM)
                .build());
    }

    /**
     * 人工入库/出库。type仅允许InventoryAdjustDto约定的四种类型。
     */
    @Transactional(rollbackFor = Exception.class)
    public InventoryOperationVo adjust(InventoryCommand command) {
        if (command == null || command.getQuantity() == null || command.getQuantity() <= 0) {
            throw new IllegalArgumentException("调整数量必须大于0");
        }
        int quantity = command.getQuantity();
        String type = command.getBizType();
        int direction;
        if (InventoryConsts.BIZ_PURCHASE_IN.equals(type) || InventoryConsts.BIZ_OTHER_IN.equals(type)) {
            direction = 1;
        } else if (InventoryConsts.BIZ_DAMAGE_OUT.equals(type) || InventoryConsts.BIZ_OTHER_OUT.equals(type)) {
            direction = -1;
        } else {
            throw new IllegalArgumentException("不支持的人工调整类型");
        }
        command.setPoolType(InventoryConsts.POOL_SOURCE);
        command.setAvailableDelta(direction * quantity);
        command.setLockedDelta(0);
        if (!StringUtils.hasText(command.getOperatorType())) {
            command.setOperatorType(InventoryConsts.OPERATOR_MERCHANT);
        }
        if (!StringUtils.hasText(command.getOperatorName())) {
            command.setOperatorName(InventoryConsts.OPERATOR_MERCHANT);
        }
        return this.applySource(command);
    }

    /**
     * 盘点实盘：实盘=可售+锁定，实盘不得小于锁定库存。
     */
    @Transactional(rollbackFor = Exception.class)
    public InventoryOperationVo stocktake(InventoryCommand command) {
        if (command == null || command.getActualPhysical() == null || command.getActualPhysical() < 0) {
            throw new IllegalArgumentException("实盘库存必须大于等于0");
        }
        command.setPoolType(InventoryConsts.POOL_SOURCE);
        command.setTargetPhysical(command.getActualPhysical());
        command.setLockedDelta(0);
        command.setBizType(InventoryConsts.BIZ_STOCKTAKE);
        if (!StringUtils.hasText(command.getOperatorType())) {
            command.setOperatorType(InventoryConsts.OPERATOR_MERCHANT);
        }
        if (!StringUtils.hasText(command.getOperatorName())) {
            command.setOperatorName(InventoryConsts.OPERATOR_MERCHANT);
        }
        return this.applySource(command);
    }

    /**
     * SKU编辑库存差异，禁止直接覆盖stock。
     */
    @Transactional(rollbackFor = Exception.class)
    public ProductSkuEntity adjustAvailableTo(Long skuId, Integer targetAvailable, String bizNo,
                                               String idempotentKey, String operatorName) {
        if (targetAvailable == null || targetAvailable < 0) {
            throw new IllegalArgumentException("可售库存必须大于等于0");
        }
        this.applySource(InventoryCommand.builder()
                .skuId(skuId)
                .poolType(InventoryConsts.POOL_SOURCE)
                .targetAvailable(targetAvailable)
                .bizType(InventoryConsts.BIZ_SKU_EDIT)
                .bizNo(bizNo)
                .idempotentKey(idempotentKey)
                .operatorType(InventoryConsts.OPERATOR_MERCHANT)
                .operatorName(operatorName)
                .remark("编辑SKU库存")
                .build());
        return productSkuRepo.getOneById(skuId);
    }

    /**
     * 普通SKU创建后登记初始库存，不再次变更余额。
     */
    @Transactional(rollbackFor = Exception.class)
    public InventoryOperationVo recordSkuInit(Long skuId, int quantity, String idempotentKey,
                                              Long operatorId, String operatorName) {
        if (quantity < 0) {
            throw new IllegalArgumentException("初始库存不能小于0");
        }
        return this.recordExistingSourceDelta(InventoryCommand.builder()
                .skuId(skuId)
                .poolType(InventoryConsts.POOL_SOURCE)
                .availableDelta(quantity)
                .bizType(InventoryConsts.BIZ_SKU_INIT)
                .bizNo(String.valueOf(skuId))
                .idempotentKey(idempotentKey)
                .operatorType(InventoryConsts.OPERATOR_MERCHANT)
                .operatorId(operatorId)
                .operatorName(operatorName)
                .remark("创建SKU初始库存")
                .build());
    }

    /**
     * 既有链路已完成条件扣减/回补后，在同一事务内按实际delta补源SKU流水。
     */
    @Transactional(rollbackFor = Exception.class)
    public InventoryOperationVo recordExistingSourceDelta(InventoryCommand command) {
        if (command == null || command.getAvailableDelta() == null) {
            throw new IllegalArgumentException("库存变化量不能为空");
        }
        command.setPoolType(InventoryConsts.POOL_SOURCE);
        command.setLockedDelta(0);
        if (!StringUtils.hasText(command.getOperatorType())) {
            command.setOperatorType(InventoryConsts.OPERATOR_SYSTEM);
        }
        if (!StringUtils.hasText(command.getOperatorName())) {
            command.setOperatorName(InventoryConsts.OPERATOR_SYSTEM);
        }
        ProductSkuEntity sku = this.lockAndCheckShop(command.getSkuId(), command.getShopId());
        command.setShopId(sku.getShopId());
        command.setSpuId(sku.getSpuId());
        InventoryLedgerEntity replay = this.findReplay(command.getIdempotentKey());
        if (replay != null) {
            this.validateReplay(replay, command, command.getAvailableDelta(), command.getLockedDelta());
            return this.operation(replay, true);
        }
        int after = this.orZero(sku.getStock());
        int before = this.subtract(after, command.getAvailableDelta());
        if (before < 0 || after < 0) {
            throw new BaseException("库存流水与余额不一致");
        }
        sku.setStock(after);
        sku.setLockedStock(this.locked(sku));
        return this.append(command, before, after, this.locked(sku), this.locked(sku));
    }

    @Transactional(rollbackFor = Exception.class)
    public InventoryOperationVo auditSeckill(Long poolSkuId, int delta, String bizType, String bizNo,
                                              String idempotentKey, String operatorName) {
        SeckillSkuEntity poolSku = inventoryAuditRepo.lockSeckillSku(poolSkuId);
        if (poolSku == null) {
            throw new BaseException("秒杀SKU不存在");
        }
        InventoryCommand command = InventoryCommand.builder()
                .poolType(InventoryConsts.POOL_SECKILL)
                .poolSkuId(poolSkuId)
                .shopId(poolSku.getShopId())
                .spuId(poolSku.getSpuId())
                .skuId(poolSku.getSkuId())
                .bizType(bizType)
                .bizNo(bizNo)
                .idempotentKey(idempotentKey)
                .availableDelta(delta)
                .lockedDelta(0)
                .operatorType(actorType(operatorName))
                .operatorId(actorId(operatorName))
                .operatorName(StringUtils.hasText(operatorName) ? operatorName : InventoryConsts.OPERATOR_SYSTEM)
                .build();
        InventoryLedgerEntity replay = this.findReplay(idempotentKey);
        if (replay != null) {
            this.validateReplay(replay, command, delta, 0);
            return this.operation(replay, true);
        }
        int after = this.orZero(poolSku.getStock());
        int before = this.subtract(after, delta);
        if (before < 0 || after < 0) {
            throw new BaseException("秒杀库存不足");
        }
        return this.appendPool(command, before, after, 0, 0);
    }

    @Transactional(rollbackFor = Exception.class)
    public InventoryOperationVo auditGroupBuy(Long poolSkuId, int delta, String bizType, String bizNo,
                                               String idempotentKey, String operatorName) {
        GroupBuySkuEntity poolSku = inventoryAuditRepo.lockGroupBuySku(poolSkuId);
        if (poolSku == null) {
            throw new BaseException("拼团SKU不存在");
        }
        InventoryCommand command = InventoryCommand.builder()
                .poolType(InventoryConsts.POOL_GROUP_BUY)
                .poolSkuId(poolSkuId)
                .shopId(poolSku.getShopId())
                .spuId(poolSku.getSpuId())
                .skuId(poolSku.getSkuId())
                .bizType(bizType)
                .bizNo(bizNo)
                .idempotentKey(idempotentKey)
                .availableDelta(delta)
                .lockedDelta(0)
                .operatorType(actorType(operatorName))
                .operatorId(actorId(operatorName))
                .operatorName(StringUtils.hasText(operatorName) ? operatorName : InventoryConsts.OPERATOR_SYSTEM)
                .build();
        InventoryLedgerEntity replay = this.findReplay(idempotentKey);
        if (replay != null) {
            this.validateReplay(replay, command, delta, 0);
            return this.operation(replay, true);
        }
        int after = this.orZero(poolSku.getStock());
        int before = this.subtract(after, delta);
        if (before < 0 || after < 0) {
            throw new BaseException("拼团库存不足");
        }
        return this.appendPool(command, before, after, 0, 0);
    }

    @Transactional(rollbackFor = Exception.class)
    public InventoryOperationVo auditPoints(Long poolSkuId, int delta, String bizType, String bizNo,
                                             String idempotentKey, String operatorName) {
        PointsSkuEntity poolSku = inventoryAuditRepo.lockPointsSku(poolSkuId);
        if (poolSku == null) {
            throw new BaseException("积分SKU不存在");
        }
        InventoryCommand command = InventoryCommand.builder()
                .poolType(InventoryConsts.POOL_POINTS)
                .poolSkuId(poolSkuId)
                .spuId(poolSku.getSpuId())
                .bizType(bizType)
                .bizNo(bizNo)
                .idempotentKey(idempotentKey)
                .availableDelta(delta)
                .lockedDelta(0)
                .operatorType(actorType(operatorName))
                .operatorId(actorId(operatorName))
                .operatorName(StringUtils.hasText(operatorName) ? operatorName : InventoryConsts.OPERATOR_SYSTEM)
                .build();
        InventoryLedgerEntity replay = this.findReplay(idempotentKey);
        if (replay != null) {
            this.validateReplay(replay, command, delta, 0);
            return this.operation(replay, true);
        }
        int after = this.orZero(poolSku.getStock());
        int before = this.subtract(after, delta);
        if (before < 0 || after < 0) {
            throw new BaseException("积分库存不足");
        }
        return this.appendPool(command, before, after, 0, 0);
    }

    public IPage<InventorySkuVo> querySkus(Page<InventorySkuVo> page, InventorySkuQueryDto query) {
        return inventoryLedgerRepo.querySkus(page, query);
    }

    public InventoryStatsVo statsByShop(Long shopId) {
        InventoryStatsVo stats = inventoryLedgerRepo.statsByShop(shopId);
        return stats == null ? new InventoryStatsVo() : stats;
    }

    public IPage<InventoryLedgerVo> queryLedger(Page<InventoryLedgerVo> page, InventoryLedgerQueryDto query) {
        return inventoryLedgerRepo.queryLedger(page, query);
    }

    public InventoryLedgerVo detail(Long id, Long shopId) {
        InventoryLedgerVo detail = inventoryLedgerRepo.detail(id, shopId);
        if (detail == null) {
            throw new BaseException("库存流水不存在");
        }
        return detail;
    }

    public int warningThreshold(Long shopId) {
        return inventoryConfigRepo.warningThreshold(shopId);
    }

    public void saveWarningThreshold(Long shopId, Integer warningThreshold) {
        inventoryConfigRepo.saveThreshold(shopId, warningThreshold);
    }

    public IPage<InventoryShopSummaryVo> queryShops(Page<InventoryShopSummaryVo> page, InventoryShopQueryDto query) {
        return inventoryLedgerRepo.queryShops(page, query);
    }

    private InventoryOperationVo applySource(InventoryCommand command) {
        if (command == null || command.getSkuId() == null) {
            throw new IllegalArgumentException("SKU不能为空");
        }
        ProductSkuEntity sku = this.lockAndCheckShop(command.getSkuId(), command.getShopId());
        command.setShopId(sku.getShopId());
        command.setSpuId(sku.getSpuId());
        command.setPoolType(InventoryConsts.POOL_SOURCE);

        InventoryLedgerEntity replay = this.findReplay(command.getIdempotentKey());
        if (replay != null) {
            this.validateReplay(replay, command, this.orZero(command.getAvailableDelta()),
                    this.orZero(command.getLockedDelta()));
            return this.operation(replay, true);
        }

        int availableBefore = this.orZero(sku.getStock());
        int lockedBefore = this.locked(sku);
        int availableAfter;
        int lockedAfter;
        if (command.getTargetPhysical() != null) {
            lockedAfter = lockedBefore + this.orZero(command.getLockedDelta());
            if (command.getTargetPhysical() < lockedAfter) {
                throw new BaseException("实盘库存不能小于锁定库存");
            }
            availableAfter = command.getTargetPhysical() - lockedAfter;
        } else if (command.getTargetAvailable() != null || command.getTargetLocked() != null) {
            availableAfter = command.getTargetAvailable() == null
                    ? availableBefore : command.getTargetAvailable();
            lockedAfter = command.getTargetLocked() == null
                    ? lockedBefore : command.getTargetLocked();
        } else {
            availableAfter = this.add(availableBefore, this.orZero(command.getAvailableDelta()));
            lockedAfter = this.add(lockedBefore, this.orZero(command.getLockedDelta()));
        }
        int availableDelta = this.subtract(availableAfter, availableBefore);
        int lockedDelta = this.subtract(lockedAfter, lockedBefore);
        command.setAvailableDelta(availableDelta);
        command.setLockedDelta(lockedDelta);
        if ((availableDelta != 0 || lockedDelta != 0)
                && !productSkuRepo.changeStockAndLocked(sku.getId(), availableDelta, lockedDelta)) {
            throw new BaseException("库存不足或库存已变化，请刷新后重试");
        }
        sku.setStock(availableAfter);
        sku.setLockedStock(lockedAfter);
        return this.append(command, availableBefore, availableAfter, lockedBefore, lockedAfter);
    }

    private ProductSkuEntity lockAndCheckShop(Long skuId, Long shopId) {
        ProductSkuEntity sku = productSkuRepo.findOneByIdForUpdate(skuId);
        if (sku == null) {
            throw new BaseException("SKU不存在");
        }
        if (shopId != null && !Objects.equals(shopId, sku.getShopId())) {
            throw new BaseException("无权操作该SKU");
        }
        return sku;
    }

    private InventoryLedgerEntity findReplay(String idempotentKey) {
        if (!StringUtils.hasText(idempotentKey)) {
            throw new IllegalArgumentException("幂等键不能为空");
        }
        if (idempotentKey.length() > 128) {
            throw new IllegalArgumentException("幂等键长度不能超过128");
        }
        return inventoryLedgerRepo.findByKey(idempotentKey);
    }

    private void validateReplay(InventoryLedgerEntity replay, InventoryCommand command,
                                int availableDelta, int lockedDelta) {
        boolean operationMatches = Objects.equals(replay.getPoolType(), command.getPoolType())
                && Objects.equals(replay.getPoolSkuId(), command.getPoolSkuId())
                && Objects.equals(replay.getShopId(), command.getShopId())
                && Objects.equals(replay.getSpuId(), command.getSpuId())
                && Objects.equals(replay.getSkuId(), command.getSkuId())
                && Objects.equals(replay.getBizType(), command.getBizType())
                && Objects.equals(replay.getBizNo(), command.getBizNo());
        boolean requestMatches;
        if (command.getTargetPhysical() != null) {
            requestMatches = Objects.equals(replay.getPhysicalAfter(), command.getTargetPhysical());
        } else if (command.getTargetAvailable() != null || command.getTargetLocked() != null) {
            requestMatches = (command.getTargetAvailable() == null
                    || Objects.equals(replay.getAvailableAfter(), command.getTargetAvailable()))
                    && (command.getTargetLocked() == null
                    || Objects.equals(replay.getLockedAfter(), command.getTargetLocked()));
        } else {
            requestMatches = Objects.equals(replay.getAvailableDelta(), availableDelta)
                    && Objects.equals(replay.getLockedDelta(), lockedDelta);
        }
        if (!operationMatches || !requestMatches) {
            throw new BaseException("幂等键已被其他库存操作使用");
        }
    }

    private String actorType(String operatorName) {
        if (!StringUtils.hasText(operatorName) || InventoryConsts.OPERATOR_SYSTEM.equals(operatorName)) {
            return InventoryConsts.OPERATOR_SYSTEM;
        }
        if (InventoryConsts.OPERATOR_PLATFORM.equals(operatorName)) {
            return InventoryConsts.OPERATOR_PLATFORM;
        }
        return operatorName.chars().allMatch(Character::isDigit)
                ? InventoryConsts.OPERATOR_MERCHANT : InventoryConsts.OPERATOR_SYSTEM;
    }

    private Long actorId(String operatorName) {
        if (!StringUtils.hasText(operatorName) || !operatorName.chars().allMatch(Character::isDigit)) {
            return null;
        }
        try {
            return Long.valueOf(operatorName);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private InventoryOperationVo append(InventoryCommand command,
                                         int availableBefore, int availableAfter,
                                         int lockedBefore, int lockedAfter) {
        return this.appendPool(command, this.add(availableBefore, lockedBefore),
                this.add(availableAfter, lockedAfter), lockedBefore, lockedAfter);
    }

    private InventoryOperationVo appendPool(InventoryCommand command, int physicalBefore, int physicalAfter,
                                            int lockedBefore, int lockedAfter) {
        int availableBefore = this.subtract(physicalBefore, lockedBefore);
        int availableAfter = this.subtract(physicalAfter, lockedAfter);
        InventoryLedgerEntity ledger = new InventoryLedgerEntity();
        ledger.setPoolType(command.getPoolType());
        ledger.setPoolSkuId(command.getPoolSkuId());
        ledger.setShopId(command.getShopId());
        ledger.setSpuId(command.getSpuId());
        ledger.setSkuId(command.getSkuId());
        ledger.setBizType(command.getBizType());
        ledger.setBizNo(command.getBizNo());
        ledger.setIdempotentKey(command.getIdempotentKey());
        ledger.setPhysicalBefore(physicalBefore);
        ledger.setPhysicalAfter(physicalAfter);
        ledger.setDelta(this.subtract(physicalAfter, physicalBefore));
        ledger.setAvailableBefore(availableBefore);
        ledger.setAvailableAfter(availableAfter);
        ledger.setAvailableDelta(this.subtract(availableAfter, availableBefore));
        ledger.setLockedBefore(lockedBefore);
        ledger.setLockedAfter(lockedAfter);
        ledger.setLockedDelta(this.subtract(lockedAfter, lockedBefore));
        ledger.setOperatorType(command.getOperatorType());
        ledger.setOperatorId(command.getOperatorId());
        ledger.setOperatorName(command.getOperatorName());
        ledger.setRemark(command.getRemark());
        if (!inventoryLedgerRepo.insert(ledger)) {
            throw new BaseException("库存流水写入失败");
        }
        return this.operation(ledger, false);
    }

    private InventoryOperationVo operation(InventoryLedgerEntity ledger, boolean replay) {
        InventoryOperationVo vo = new InventoryOperationVo();
        vo.setId(ledger.getId());
        vo.setPoolType(ledger.getPoolType());
        vo.setPoolSkuId(ledger.getPoolSkuId());
        vo.setShopId(ledger.getShopId());
        vo.setSpuId(ledger.getSpuId());
        vo.setSkuId(ledger.getSkuId());
        vo.setBizType(ledger.getBizType());
        vo.setBizNo(ledger.getBizNo());
        vo.setIdempotentKey(ledger.getIdempotentKey());
        vo.setPhysicalBefore(ledger.getPhysicalBefore());
        vo.setPhysicalAfter(ledger.getPhysicalAfter());
        vo.setDelta(ledger.getDelta());
        vo.setAvailableBefore(ledger.getAvailableBefore());
        vo.setAvailableAfter(ledger.getAvailableAfter());
        vo.setAvailableDelta(ledger.getAvailableDelta());
        vo.setLockedBefore(ledger.getLockedBefore());
        vo.setLockedAfter(ledger.getLockedAfter());
        vo.setLockedDelta(ledger.getLockedDelta());
        vo.setOperatorType(ledger.getOperatorType());
        vo.setOperatorId(ledger.getOperatorId());
        vo.setOperatorName(ledger.getOperatorName());
        vo.setRemark(ledger.getRemark());
        vo.setCreateTime(ledger.getCreateTime());
        vo.setIdempotentReplay(replay);
        return vo;
    }

    private int locked(ProductSkuEntity sku) {
        return this.orZero(sku.getLockedStock());
    }

    private int orZero(Integer value) {
        return value == null ? 0 : value;
    }

    private int add(int left, int right) {
        try {
            return Math.addExact(left, right);
        } catch (ArithmeticException e) {
            throw new BaseException("库存数值超出范围");
        }
    }

    private int subtract(int left, int right) {
        try {
            return Math.subtractExact(left, right);
        } catch (ArithmeticException e) {
            throw new BaseException("库存数值超出范围");
        }
    }
}
