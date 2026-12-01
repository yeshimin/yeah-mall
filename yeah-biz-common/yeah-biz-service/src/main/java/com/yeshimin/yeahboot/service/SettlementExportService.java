package com.yeshimin.yeahboot.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.domain.dto.SettlementLedgerQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.ShopEntity;
import com.yeshimin.yeahboot.data.domain.entity.ShopSettlementLedgerEntity;
import com.yeshimin.yeahboot.data.repository.ShopRepo;
import com.yeshimin.yeahboot.data.repository.ShopSettlementLedgerRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 结算台账导出，汇总与明细共享筛选条件。 */
@Service
@RequiredArgsConstructor
public class SettlementExportService {

    private final ShopSettlementLedgerRepo ledgerRepo;
    private final ShopRepo shopRepo;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public void export(HttpServletResponse response, SettlementLedgerQueryDto query, boolean platform) throws IOException {
        if (query == null || (!platform && query.getShopId() == null)) {
            throw new BaseException("缺少结算导出权限范围");
        }
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", MallCsvWriter.contentDisposition("settlements-" + System.currentTimeMillis() + ".csv"));
        Map<String, Object> summary = ledgerRepo.exportSummary(buildFilters(query));
        try (MallCsvWriter csv = new MallCsvWriter(response.getOutputStream())) {
            csv.writeRow("台账数", "订单数", "原始金额(grossAmount)", "平台佣金(platformCommission)", "结算净额(amount)");
            csv.writeRow(OrderExportService.number(summary.get("ledgerCount")), OrderExportService.number(summary.get("orderCount")),
                    OrderExportService.number(summary.get("grossAmount")), OrderExportService.number(summary.get("platformCommission")),
                    OrderExportService.number(summary.get("amount")));
            csv.writeRow();
            csv.writeRow("结算批次号", "店铺ID", "店铺名称", "订单号", "业务类型", "原始金额", "平台佣金比例(%)",
                    "平台佣金", "结算净额", "状态", "创建时间", "结算时间");
            LocalDateTime cursorTime = null;
            Long cursorId = null;
            while (true) {
                QueryWrapper<ShopSettlementLedgerEntity> wrapper = buildWrapper(query, platform);
                wrapper.orderByAsc("create_time", "id");
                if (cursorTime != null && cursorId != null) {
                    OrderExportService.applyCursor(wrapper, cursorTime, cursorId);
                }
                List<ShopSettlementLedgerEntity> records = ledgerRepo.page(
                        new Page<ShopSettlementLedgerEntity>(1, MallCsvWriter.maxBatchSize()), wrapper).getRecords();
                if (records.isEmpty()) {
                    break;
                }
                enrichShops(records);
                for (ShopSettlementLedgerEntity ledger : records) {
                    csv.writeRow(ledger.getSettlementNo(), ledger.getShopId(), ledger.getShopName(), ledger.getOrderNo(),
                            ledger.getBizType(), ledger.getGrossAmount(), ledger.getCommissionRate(), ledger.getCommissionAmount(),
                            ledger.getAmount(), ledger.getStatus(), OrderExportService.time(ledger.getCreateTime()),
                            OrderExportService.time(ledger.getSettledTime()));
                }
                ShopSettlementLedgerEntity last = records.get(records.size() - 1);
                cursorTime = last.getCreateTime();
                cursorId = last.getId();
                csv.flush();
                if (records.size() < MallCsvWriter.maxBatchSize()) {
                    break;
                }
            }
            csv.flush();
        }
    }

    QueryWrapper<ShopSettlementLedgerEntity> buildWrapper(SettlementLedgerQueryDto query, boolean platform) {
        QueryWrapper<ShopSettlementLedgerEntity> wrapper = buildFilters(query);
        wrapper.select("id", "create_time", "shop_id", "settlement_no", "order_no", "biz_type",
                "gross_amount", "commission_rate", "commission_amount", "amount", "status", "settled_time");
        wrapper.orderByAsc("create_time", "id");
        return wrapper;
    }

    private QueryWrapper<ShopSettlementLedgerEntity> buildFilters(SettlementLedgerQueryDto query) {
        QueryWrapper<ShopSettlementLedgerEntity> wrapper = new QueryWrapper<>();
        wrapper.eq(query.getShopId() != null, "shop_id", query.getShopId())
                .like(StrUtil.isNotBlank(query.getOrderNo()), "order_no", StrUtil.trim(query.getOrderNo()))
                .eq(StrUtil.isNotBlank(query.getBizType()), "biz_type", query.getBizType())
                .eq(StrUtil.isNotBlank(query.getStatus()), "status", query.getStatus())
                .eq(StrUtil.isNotBlank(query.getSettlementNo()), "settlement_no", query.getSettlementNo())
                .ge(query.getCreateTimeStart() != null, "create_time", query.getCreateTimeStart())
                .le(query.getCreateTimeEnd() != null, "create_time", query.getCreateTimeEnd())
                .ge(query.getSettledTimeStart() != null, "settled_time", query.getSettledTimeStart())
                .le(query.getSettledTimeEnd() != null, "settled_time", query.getSettledTimeEnd());
        return wrapper;
    }

    private void enrichShops(List<ShopSettlementLedgerEntity> records) {
        Set<Long> ids = records.stream().map(ShopSettlementLedgerEntity::getShopId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, ShopEntity> shops = ids.isEmpty() ? Collections.emptyMap()
                : shopRepo.findListByIds(ids).stream().collect(Collectors.toMap(ShopEntity::getId, Function.identity(), (a, b) -> a));
        for (ShopSettlementLedgerEntity record : records) {
            ShopEntity shop = shops.get(record.getShopId());
            record.setShopName(shop == null ? "" : shop.getShopName());
        }
    }
}
