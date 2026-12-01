package com.yeshimin.yeahboot.admin.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.admin.domain.dto.SettlementConfirmDto;
import com.yeshimin.yeahboot.admin.domain.dto.SettlementPreviewDto;
import com.yeshimin.yeahboot.data.common.enums.SettlementLedgerStatusEnum;
import com.yeshimin.yeahboot.data.domain.dto.SettlementLedgerQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.ShopEntity;
import com.yeshimin.yeahboot.data.domain.entity.ShopSettlementLedgerEntity;
import com.yeshimin.yeahboot.data.domain.vo.SettlementPreviewVo;
import com.yeshimin.yeahboot.data.domain.vo.SettlementStatsVo;
import com.yeshimin.yeahboot.data.repository.ShopRepo;
import com.yeshimin.yeahboot.data.repository.ShopSettlementLedgerRepo;
import com.yeshimin.yeahboot.service.ShopSettlementService;
import com.yeshimin.yeahboot.service.SettlementExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 平台商家结算服务
 */
@Service
@RequiredArgsConstructor
public class AdminSettlementService {

    private final ShopSettlementLedgerRepo ledgerRepo;
    private final ShopRepo shopRepo;
    private final ShopSettlementService settlementService;
    private final SettlementExportService exportService;

    public void export(SettlementLedgerQueryDto query, HttpServletResponse response) throws IOException {
        exportService.export(response, query, true);
    }

    /**
     * 查询商家结算台账
     */
    public IPage<ShopSettlementLedgerEntity> query(
            Page<ShopSettlementLedgerEntity> page, SettlementLedgerQueryDto query) {
        IPage<ShopSettlementLedgerEntity> result = ledgerRepo.page(page, this.buildQueryWrapper(query, true)
                .orderByDesc(ShopSettlementLedgerEntity::getCreateTime, ShopSettlementLedgerEntity::getId));
        this.enrichShops(result.getRecords());
        return result;
    }

    /**
     * 统计商家结算台账
     */
    public SettlementStatsVo stats(SettlementLedgerQueryDto query) {
        LambdaQueryWrapper<ShopSettlementLedgerEntity> wrapper = this.buildQueryWrapper(query, false);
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

    /**
     * 确认线下打款
     */
    public String settle(SettlementConfirmDto dto) {
        return settlementService.settle(
                dto.getIds(), dto.getExpectedAmount(), dto.getExpectedRecordCount(),
                dto.getSettlementAccountId(), dto.getTransactionNo(), dto.getProof(), dto.getRemark());
    }

    /**
     * 预览线下结算金额
     */
    public SettlementPreviewVo preview(SettlementPreviewDto dto) {
        return settlementService.preview(dto.getIds());
    }

    private LambdaQueryWrapper<ShopSettlementLedgerEntity> buildQueryWrapper(
            SettlementLedgerQueryDto query, boolean includeStatus) {
        LambdaQueryWrapper<ShopSettlementLedgerEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(query.getShopId() != null, ShopSettlementLedgerEntity::getShopId, query.getShopId());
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

    private void enrichShops(List<ShopSettlementLedgerEntity> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Set<Long> shopIds = records.stream()
                .map(ShopSettlementLedgerEntity::getShopId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (shopIds.isEmpty()) {
            return;
        }
        Map<Long, ShopEntity> shopMap = shopRepo.findListByIds(shopIds).stream()
                .collect(Collectors.toMap(ShopEntity::getId, Function.identity(), (left, right) -> left));
        for (ShopSettlementLedgerEntity record : records) {
            ShopEntity shop = shopMap.get(record.getShopId());
            if (shop != null) {
                record.setShopName(shop.getShopName());
                record.setShopNo(shop.getShopNo());
            }
        }
    }
}