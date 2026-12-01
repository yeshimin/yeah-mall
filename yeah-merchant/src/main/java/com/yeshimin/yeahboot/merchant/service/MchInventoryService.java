package com.yeshimin.yeahboot.merchant.service;

import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.common.consts.InventoryConsts;
import com.yeshimin.yeahboot.data.domain.dto.InventoryAdjustDto;
import com.yeshimin.yeahboot.data.domain.dto.InventoryCommand;
import com.yeshimin.yeahboot.data.domain.dto.InventoryLedgerQueryDto;
import com.yeshimin.yeahboot.data.domain.dto.InventorySkuQueryDto;
import com.yeshimin.yeahboot.data.domain.dto.InventoryStocktakeDto;
import com.yeshimin.yeahboot.data.domain.dto.InventoryWarningThresholdDto;
import com.yeshimin.yeahboot.data.domain.vo.InventoryLedgerVo;
import com.yeshimin.yeahboot.data.domain.vo.InventoryOperationVo;
import com.yeshimin.yeahboot.data.domain.vo.InventorySkuVo;
import com.yeshimin.yeahboot.data.domain.vo.InventoryStatsVo;
import com.yeshimin.yeahboot.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;

@Service
@RequiredArgsConstructor
public class MchInventoryService {

    private final PermissionService permissionService;
    private final InventoryService inventoryService;

    public IPage<InventorySkuVo> querySkus(Long userId, InventorySkuQueryDto query) {
        permissionService.checkShop(userId, query.getShopId());
        this.checkSkuState(query.getState());
        return inventoryService.querySkus(new Page<>(query.getPage(), query.getLimit()), query);
    }

    public InventoryStatsVo stats(Long userId, Long shopId) {
        permissionService.checkShop(userId, shopId);
        return inventoryService.statsByShop(shopId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void saveWarningThreshold(Long userId, InventoryWarningThresholdDto dto) {
        permissionService.checkShop(userId, dto.getShopId());
        inventoryService.saveWarningThreshold(dto.getShopId(), dto.getWarningThreshold());
    }

    @Transactional(rollbackFor = Exception.class)
    public InventoryOperationVo adjust(Long userId, InventoryAdjustDto dto) {
        permissionService.checkShop(userId, dto.getShopId());
        permissionService.checkSku(dto.getShopId(), dto.getSkuId());
        return inventoryService.adjust(InventoryCommand.builder()
                .shopId(dto.getShopId())
                .skuId(dto.getSkuId())
                .bizType(dto.getType())
                .bizNo(dto.getIdempotentKey())
                .idempotentKey(scopedKey(userId, dto.getIdempotentKey()))
                .quantity(dto.getQuantity())
                .operatorType(InventoryConsts.OPERATOR_MERCHANT)
                .operatorId(userId)
                .operatorName(String.valueOf(userId))
                .remark(dto.getRemark())
                .build());
    }

    @Transactional(rollbackFor = Exception.class)
    public InventoryOperationVo stocktake(Long userId, InventoryStocktakeDto dto) {
        permissionService.checkShop(userId, dto.getShopId());
        permissionService.checkSku(dto.getShopId(), dto.getSkuId());
        return inventoryService.stocktake(InventoryCommand.builder()
                .shopId(dto.getShopId())
                .skuId(dto.getSkuId())
                .actualPhysical(dto.getActualPhysical())
                .bizNo(dto.getIdempotentKey())
                .idempotentKey(scopedKey(userId, dto.getIdempotentKey()))
                .operatorType(InventoryConsts.OPERATOR_MERCHANT)
                .operatorId(userId)
                .operatorName(String.valueOf(userId))
                .remark(dto.getRemark())
                .build());
    }

    public IPage<InventoryLedgerVo> queryLedger(Long userId, InventoryLedgerQueryDto query) {
        permissionService.checkShop(userId, query.getShopId());
        if (query.getSkuId() != null) {
            permissionService.checkSku(query.getShopId(), query.getSkuId());
        }
        return inventoryService.queryLedger(new Page<>(query.getPage(), query.getLimit()), query);
    }

    public InventoryLedgerVo detail(Long userId, Long shopId, Long id) {
        permissionService.checkShop(userId, shopId);
        return inventoryService.detail(id, shopId);
    }

    private String scopedKey(Long userId, String idempotentKey) {
        return "MCH:" + DigestUtil.sha256Hex(userId + ":" + idempotentKey);
    }

    private void checkSkuState(String state) {
        if (state != null && !state.trim().isEmpty()
                && !Arrays.asList(InventoryConsts.STATUS_NORMAL, InventoryConsts.STATUS_WARNING,
                InventoryConsts.STATUS_OUT).contains(state)) {
            throw new BaseException("库存状态不正确");
        }
    }
}
