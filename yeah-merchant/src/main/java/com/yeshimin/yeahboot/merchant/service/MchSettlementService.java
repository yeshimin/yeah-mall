package com.yeshimin.yeahboot.merchant.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.data.common.enums.SettlementLedgerStatusEnum;
import com.yeshimin.yeahboot.data.domain.dto.SettlementLedgerQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.ShopEntity;
import com.yeshimin.yeahboot.data.domain.entity.ShopSettlementLedgerEntity;
import com.yeshimin.yeahboot.data.domain.vo.SettlementStatsVo;
import com.yeshimin.yeahboot.data.repository.ShopSettlementLedgerRepo;
import com.yeshimin.yeahboot.service.SettlementExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 商家结算查询服务
 */
@Service
@RequiredArgsConstructor
public class MchSettlementService {

    private final PermissionService permissionService;
    private final ShopSettlementLedgerRepo ledgerRepo;
    private final SettlementExportService exportService;

    public void export(Long mchId, SettlementLedgerQueryDto query, HttpServletResponse response) throws IOException {
        permissionService.getShop(mchId, query.getShopId());
        exportService.export(response, query, false);
    }

    /**
     * 查询当前店铺结算台账
     */
    public IPage<ShopSettlementLedgerEntity> query(
            Long mchId, Page<ShopSettlementLedgerEntity> page, SettlementLedgerQueryDto query) {
        ShopEntity shop = permissionService.getShop(mchId, query.getShopId());
        IPage<ShopSettlementLedgerEntity> result = ledgerRepo.page(page, this.buildQueryWrapper(mchId, query, true)
                .orderByDesc(ShopSettlementLedgerEntity::getCreateTime, ShopSettlementLedgerEntity::getId));
        for (ShopSettlementLedgerEntity record : result.getRecords()) {
            record.setShopName(shop.getShopName());
            record.setShopNo(shop.getShopNo());
        }
        return result;
    }

    /**
     * 统计当前店铺结算台账
     */
    public SettlementStatsVo stats(Long mchId, SettlementLedgerQueryDto query) {
        permissionService.getShop(mchId, query.getShopId());
        LambdaQueryWrapper<ShopSettlementLedgerEntity> wrapper = this.buildQueryWrapper(mchId, query, false);
        wrapper.select(ShopSettlementLedgerEntity::getAmount,
                ShopSettlementLedgerEntity::getStatus,
                ShopSettlementLedgerEntity::getAvailableTime);
        List<ShopSettlementLedgerEntity> records = ledgerRepo.list(wrapper);

        SettlementStatsVo stats = new SettlementStatsVo();
        LocalDateTime now = LocalDateTime.now();
        for (ShopSettlementLedgerEntity record : records) {
            BigDecimal amount = record.getAmount() == null ? BigDecimal.ZERO : record.getAmount();
            if (SettlementLedgerStatusEnum.PENDING.getValue().equals(record.getStatus())) {
                stats.setPendingAmount(stats.getPendingAmount().add(amount));
                stats.setPendingCount(stats.getPendingCount() + 1);
                if (record.getAvailableTime() == null || !record.getAvailableTime().isAfter(now)) {
                    stats.setAvailableAmount(stats.getAvailableAmount().add(amount));
                    stats.setAvailableCount(stats.getAvailableCount() + 1);
                }
            } else if (SettlementLedgerStatusEnum.SETTLED.getValue().equals(record.getStatus())) {
                stats.setSettledAmount(stats.getSettledAmount().add(amount));
                stats.setSettledCount(stats.getSettledCount() + 1);
            } else if (SettlementLedgerStatusEnum.CANCELED.getValue().equals(record.getStatus())) {
                stats.setCanceledCount(stats.getCanceledCount() + 1);
            }
        }
        return stats;
    }

    private LambdaQueryWrapper<ShopSettlementLedgerEntity> buildQueryWrapper(
            Long mchId, SettlementLedgerQueryDto query, boolean includeStatus) {
        LambdaQueryWrapper<ShopSettlementLedgerEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ShopSettlementLedgerEntity::getMchId, mchId)
                .eq(ShopSettlementLedgerEntity::getShopId, query.getShopId());
        wrapper.eq(StrUtil.isNotBlank(query.getBizType()),
                ShopSettlementLedgerEntity::getBizType, query.getBizType());
        wrapper.eq(includeStatus && StrUtil.isNotBlank(query.getStatus()),
                ShopSettlementLedgerEntity::getStatus, query.getStatus());
        wrapper.like(StrUtil.isNotBlank(query.getOrderNo()),
                ShopSettlementLedgerEntity::getOrderNo, query.getOrderNo());
        wrapper.eq(StrUtil.isNotBlank(query.getSettlementNo()),
                ShopSettlementLedgerEntity::getSettlementNo, query.getSettlementNo());
        wrapper.ge(query.getCreateTimeStart() != null, ShopSettlementLedgerEntity::getCreateTime, query.getCreateTimeStart())
                .le(query.getCreateTimeEnd() != null, ShopSettlementLedgerEntity::getCreateTime, query.getCreateTimeEnd())
                .ge(query.getSettledTimeStart() != null, ShopSettlementLedgerEntity::getSettledTime, query.getSettledTimeStart())
                .le(query.getSettledTimeEnd() != null, ShopSettlementLedgerEntity::getSettledTime, query.getSettledTimeEnd());
        return wrapper;
    }
}