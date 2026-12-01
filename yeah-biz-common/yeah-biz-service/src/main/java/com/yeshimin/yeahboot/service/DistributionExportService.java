package com.yeshimin.yeahboot.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.common.enums.DistributionCommissionStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.DistributionCommissionTypeEnum;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionCommissionEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPayoutEntity;
import com.yeshimin.yeahboot.data.domain.entity.MemberEntity;
import com.yeshimin.yeahboot.data.domain.entity.ShopEntity;
import com.yeshimin.yeahboot.data.repository.MchDistributionCommissionRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionPayoutRepo;
import com.yeshimin.yeahboot.data.repository.MemberRepo;
import com.yeshimin.yeahboot.data.repository.ShopRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 分销佣金和打款只读导出，商家范围由调用方校验后强制传入。 */
@Service
@RequiredArgsConstructor
public class DistributionExportService {

    private final MchDistributionCommissionRepo commissionRepo;
    private final MchDistributionPayoutRepo payoutRepo;
    private final ShopRepo shopRepo;
    private final MemberRepo memberRepo;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public void exportCommissions(HttpServletResponse response, Long shopId, Long promoterMemberId,
                                  String status, String orderNo, LocalDateTime start, LocalDateTime end,
                                  boolean platform) throws IOException {
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", MallCsvWriter.contentDisposition("distribution-commissions-" + System.currentTimeMillis() + ".csv"));
        LocalDateTime availableCutoff = LocalDateTime.now();
        try (MallCsvWriter csv = new MallCsvWriter(response.getOutputStream())) {
            csv.writeRow("店铺ID", "店铺名称", "推广员显示名", "订单号", "商品", "层级", "类型", "佣金基数(baseAmount)",
                    "费率(%)", "正常佣金", "退款冲减/追回", "佣金净额", "状态", "可结算时间", "打款时间", "创建时间");
            LocalDateTime cursorTime = null;
            Long cursorId = null;
            while (true) {
                QueryWrapper<MchDistributionCommissionEntity> wrapper = commissionWrapper(shopId, promoterMemberId,
                        status, orderNo, start, end, platform, availableCutoff);
                wrapper.orderByAsc("create_time", "id");
                if (cursorTime != null && cursorId != null) {
                    OrderExportService.applyCursor(wrapper, cursorTime, cursorId);
                }
                List<MchDistributionCommissionEntity> records = commissionRepo.page(
                        new Page<MchDistributionCommissionEntity>(1, MallCsvWriter.maxBatchSize()), wrapper).getRecords();
                if (records.isEmpty()) {
                    break;
                }
                enrich(records);
                for (MchDistributionCommissionEntity item : records) {
                    boolean clawback = Integer.valueOf(DistributionCommissionTypeEnum.CLAWBACK.getValue()).equals(item.getCommissionType());
                    BigDecimal amount = item.getAmount() == null ? BigDecimal.ZERO : item.getAmount();
                    csv.writeRow(item.getShopId(), item.getShopName(), item.getPromoterNickname(), item.getOrderNo(),
                            item.getSpuName() + (StrUtil.isBlank(item.getSkuName()) ? "" : " / " + item.getSkuName()),
                            item.getLevel(), item.getCommissionType(), item.getBaseAmount(), item.getRate(),
                            clawback ? BigDecimal.ZERO : amount, clawback ? amount : BigDecimal.ZERO, amount,
                            item.getStatus(), OrderExportService.time(item.getAvailableTime()),
                            OrderExportService.time(item.getSettledTime()), OrderExportService.time(item.getCreateTime()));
                }
                MchDistributionCommissionEntity last = records.get(records.size() - 1);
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

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public void exportPayouts(HttpServletResponse response, Long shopId, Long promoterMemberId,
                              String status, LocalDateTime start, LocalDateTime end, boolean platform) throws IOException {
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", MallCsvWriter.contentDisposition("distribution-payouts-" + System.currentTimeMillis() + ".csv"));
        try (MallCsvWriter csv = new MallCsvWriter(response.getOutputStream())) {
            csv.writeRow("店铺ID", "店铺名称", "打款批次号", "推广员显示名", "佣金记录数", "金额", "状态", "创建时间", "确认时间");
            LocalDateTime cursorTime = null;
            Long cursorId = null;
            while (true) {
                QueryWrapper<MchDistributionPayoutEntity> wrapper = payoutWrapper(shopId, promoterMemberId, status, start, end, platform);
                wrapper.orderByAsc("create_time", "id");
                if (cursorTime != null && cursorId != null) {
                    OrderExportService.applyCursor(wrapper, cursorTime, cursorId);
                }
                List<MchDistributionPayoutEntity> records = payoutRepo.page(
                        new Page<MchDistributionPayoutEntity>(1, MallCsvWriter.maxBatchSize()), wrapper).getRecords();
                if (records.isEmpty()) {
                    break;
                }
                enrichPayouts(records);
                for (MchDistributionPayoutEntity item : records) {
                    csv.writeRow(item.getShopId(), item.getShopName(), item.getPayoutNo(), item.getPromoterNickname(),
                            item.getCommissionCount(), item.getAmount(), item.getStatus(),
                            OrderExportService.time(item.getCreateTime()), OrderExportService.time(item.getPaidTime()));
                }
                MchDistributionPayoutEntity last = records.get(records.size() - 1);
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

    public IPage<MchDistributionCommissionEntity> pageCommissions(Long shopId, Long promoterMemberId,
            String status, String orderNo, LocalDateTime start, LocalDateTime end, Page<MchDistributionCommissionEntity> page) {
        QueryWrapper<MchDistributionCommissionEntity> wrapper = commissionWrapper(shopId, promoterMemberId, status, orderNo, start, end, false);
        wrapper.orderByDesc("create_time", "id");
        IPage<MchDistributionCommissionEntity> result = commissionRepo.page(page, wrapper);
        enrich(result.getRecords());
        return result;
    }

    public IPage<MchDistributionPayoutEntity> pagePayouts(Long shopId, Long promoterMemberId,
            String status, LocalDateTime start, LocalDateTime end, Page<MchDistributionPayoutEntity> page) {
        QueryWrapper<MchDistributionPayoutEntity> wrapper = payoutWrapper(shopId, promoterMemberId, status, start, end, false);
        wrapper.orderByDesc("create_time", "id");
        IPage<MchDistributionPayoutEntity> result = payoutRepo.page(page, wrapper);
        enrichPayouts(result.getRecords());
        return result;
    }

    public IPage<MchDistributionCommissionEntity> pagePlatformCommissions(Long shopId, Long promoterMemberId,
            String status, String orderNo, LocalDateTime start, LocalDateTime end, Page<MchDistributionCommissionEntity> page) {
        QueryWrapper<MchDistributionCommissionEntity> wrapper = commissionWrapper(shopId, promoterMemberId, status, orderNo, start, end, true);
        wrapper.orderByDesc("create_time", "id");
        IPage<MchDistributionCommissionEntity> result = commissionRepo.page(page, wrapper);
        enrich(result.getRecords());
        return result;
    }

    public IPage<MchDistributionPayoutEntity> pagePlatformPayouts(Long shopId, Long promoterMemberId,
            String status, LocalDateTime start, LocalDateTime end, Page<MchDistributionPayoutEntity> page) {
        QueryWrapper<MchDistributionPayoutEntity> wrapper = payoutWrapper(shopId, promoterMemberId, status, start, end, true);
        wrapper.orderByDesc("create_time", "id");
        IPage<MchDistributionPayoutEntity> result = payoutRepo.page(page, wrapper);
        enrichPayouts(result.getRecords());
        return result;
    }

    QueryWrapper<MchDistributionCommissionEntity> commissionWrapper(Long shopId, Long promoterMemberId,
            String status, String orderNo, LocalDateTime start, LocalDateTime end, boolean platform) {
        return commissionWrapper(shopId, promoterMemberId, status, orderNo, start, end, platform, LocalDateTime.now());
    }

    private QueryWrapper<MchDistributionCommissionEntity> commissionWrapper(Long shopId, Long promoterMemberId,
            String status, String orderNo, LocalDateTime start, LocalDateTime end, boolean platform,
            LocalDateTime availableCutoff) {
        if (!platform && shopId == null) {
            throw new BaseException("缺少店铺权限范围");
        }
        QueryWrapper<MchDistributionCommissionEntity> wrapper = new QueryWrapper<>();
        wrapper.eq(shopId != null, "shop_id", shopId)
                .eq(promoterMemberId != null, "promoter_member_id", promoterMemberId)
                .like(StrUtil.isNotBlank(orderNo), "order_no", StrUtil.trim(orderNo))
                .ge(start != null, "create_time", start).le(end != null, "create_time", end);
        if ("available".equals(status)) {
            wrapper.eq("status", DistributionCommissionStatusEnum.PENDING.getValue())
                    .le("available_time", availableCutoff);
        } else {
            wrapper.eq(StrUtil.isNotBlank(status), "status", status);
        }
        wrapper.select("id", "create_time", "shop_id", "order_no", "promoter_member_id", "level",
                "commission_type", "base_amount", "rate", "amount", "status", "available_time",
                "settled_time", "spu_name", "sku_name");
        return wrapper;
    }

    QueryWrapper<MchDistributionPayoutEntity> payoutWrapper(Long shopId, Long promoterMemberId,
            String status, LocalDateTime start, LocalDateTime end, boolean platform) {
        if (!platform && shopId == null) {
            throw new BaseException("缺少店铺权限范围");
        }
        QueryWrapper<MchDistributionPayoutEntity> wrapper = new QueryWrapper<>();
        wrapper.eq(shopId != null, "shop_id", shopId).eq(promoterMemberId != null, "promoter_member_id", promoterMemberId)
                .eq(StrUtil.isNotBlank(status), "status", status)
                .ge(start != null, "create_time", start).le(end != null, "create_time", end);
        wrapper.select("id", "create_time", "shop_id", "promoter_member_id", "payout_no", "amount",
                "commission_count", "status", "paid_time");
        return wrapper;
    }

    private void enrich(List<MchDistributionCommissionEntity> records) {
        Set<Long> memberIds = records.stream().map(MchDistributionCommissionEntity::getPromoterMemberId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, MemberEntity> members = memberIds.isEmpty() ? Collections.emptyMap()
                : memberRepo.findListByIds(memberIds).stream().collect(Collectors.toMap(MemberEntity::getId, Function.identity(), (a, b) -> a));
        Map<Long, String> shops = shopNames(records.stream().map(MchDistributionCommissionEntity::getShopId).collect(Collectors.toSet()));
        for (MchDistributionCommissionEntity item : records) {
            MemberEntity member = members.get(item.getPromoterMemberId());
            item.setPromoterNickname(member == null || StrUtil.isBlank(member.getNickname())
                    ? "推广员" + item.getPromoterMemberId() : member.getNickname());
            item.setShopName(shops.getOrDefault(item.getShopId(), ""));
        }
    }

    private void enrichPayouts(List<MchDistributionPayoutEntity> records) {
        Set<Long> memberIds = records.stream().map(MchDistributionPayoutEntity::getPromoterMemberId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, MemberEntity> members = memberIds.isEmpty() ? Collections.emptyMap()
                : memberRepo.findListByIds(memberIds).stream().collect(Collectors.toMap(MemberEntity::getId, Function.identity(), (a, b) -> a));
        Map<Long, String> shops = shopNames(records.stream().map(MchDistributionPayoutEntity::getShopId).collect(Collectors.toSet()));
        for (MchDistributionPayoutEntity item : records) {
            MemberEntity member = members.get(item.getPromoterMemberId());
            item.setPromoterNickname(member == null || StrUtil.isBlank(member.getNickname())
                    ? "推广员" + item.getPromoterMemberId() : member.getNickname());
            item.setShopName(shops.getOrDefault(item.getShopId(), ""));
        }
    }

    private Map<Long, String> shopNames(Set<Long> ids) {
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return shopRepo.findListByIds(ids).stream().collect(Collectors.toMap(ShopEntity::getId, ShopEntity::getShopName, (a, b) -> a));
    }
}
