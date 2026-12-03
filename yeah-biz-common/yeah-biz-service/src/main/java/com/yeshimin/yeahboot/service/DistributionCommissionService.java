package com.yeshimin.yeahboot.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.common.service.IdService;
import com.yeshimin.yeahboot.data.common.enums.DistributionCommissionStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.DistributionCommissionTypeEnum;
import com.yeshimin.yeahboot.data.common.enums.DistributionEventTypeEnum;
import com.yeshimin.yeahboot.data.common.enums.DistributionPayoutStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.DistributionProductScopeEnum;
import com.yeshimin.yeahboot.data.common.enums.OrderStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.OrderTypeEnum;
import com.yeshimin.yeahboot.data.domain.entity.GroupBuySpuEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionCommissionEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionConfigEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionEventEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPayoutEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionProductRateEntity;
import com.yeshimin.yeahboot.data.domain.entity.MemberEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderItemEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderRefundEntity;
import com.yeshimin.yeahboot.data.domain.entity.SeckillSpuEntity;
import com.yeshimin.yeahboot.data.domain.entity.ShopEntity;
import com.yeshimin.yeahboot.data.domain.vo.AdminDistributionOverviewVo;
import com.yeshimin.yeahboot.data.domain.vo.DistributionMerchantRankVo;
import com.yeshimin.yeahboot.data.domain.vo.DistributionPayoutGroupVo;
import com.yeshimin.yeahboot.data.repository.GroupBuySpuRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionCommissionRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionConfigRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionEventRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionPayoutRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionRelationRepo;
import com.yeshimin.yeahboot.data.repository.MemberRepo;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import com.yeshimin.yeahboot.data.repository.SeckillSpuRepo;
import com.yeshimin.yeahboot.data.repository.ShopRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 店铺分销佣金服务：下单计佣、完成激活、退款冲减、线下打款
 */
@Service
@RequiredArgsConstructor
public class DistributionCommissionService {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
    private static final BigDecimal MIN_COMMISSION_AMOUNT = new BigDecimal("0.01");

    private final ShopDistributionService shopDistributionService;
    private final MchDistributionConfigRepo configRepo;
    private final MchDistributionCommissionRepo commissionRepo;
    private final MchDistributionPayoutRepo payoutRepo;
    private final MchDistributionEventRepo eventRepo;
    private final MchDistributionRelationRepo relationRepo;
    private final OrderRepo orderRepo;
    private final SeckillSpuRepo seckillSpuRepo;
    private final GroupBuySpuRepo groupBuySpuRepo;
    private final MemberRepo memberRepo;
    private final ShopRepo shopRepo;
    private final IdService idService;

    // ================================================================================
    // 佣金生命周期
    // ================================================================================

    /**
     * 下单时为每个订单项、每个层级生成待生效佣金
     */
    @Transactional(rollbackFor = Exception.class)
    public void createForOrder(OrderEntity order, List<OrderItemEntity> orderItems) {
        if (order == null || orderItems == null || orderItems.isEmpty()) {
            return;
        }
        MchDistributionConfigEntity config = configRepo.findByShopId(order.getShopId());
        if (config == null || !Boolean.TRUE.equals(config.getIsEnabled())) {
            return;
        }
        if (commissionRepo.countByOrderId(order.getId()) > 0) {
            return;
        }
        Map<Integer, Long> promoters = shopDistributionService.resolvePromoters(
                order.getShopId(), order.getMemberId());
        if (promoters.isEmpty()) {
            return;
        }

        List<BigDecimal> itemBases = this.allocateItemBases(order, orderItems);
        Map<Long, Long> sourceSpuMap = this.buildSourceSpuMap(order, orderItems);
        int levelCount = config.getLevelCount() == null ? 1 : Math.min(config.getLevelCount(), 2);

        for (int i = 0; i < orderItems.size(); i++) {
            OrderItemEntity item = orderItems.get(i);
            Long sourceSpuId = sourceSpuMap.getOrDefault(item.getSpuId(), item.getSpuId());
            MchDistributionProductRateEntity override =
                    shopDistributionService.findProductRate(order.getShopId(), sourceSpuId);

            // 商品单独停用分销
            if (override != null && Boolean.FALSE.equals(override.getIsEnabled())) {
                continue;
            }
            // 指定商品模式只对已配置费率的商品计佣
            boolean selectedScope = DistributionProductScopeEnum.SELECTED.getValue()
                    .equals(String.valueOf(config.getProductScope()));
            if (selectedScope && override == null) {
                continue;
            }

            BigDecimal baseAmount = itemBases.get(i);
            if (baseAmount.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal level1Rate = override != null && override.getLevel1Rate() != null
                    ? override.getLevel1Rate() : config.getLevel1Rate();
            BigDecimal level2Rate = override != null && override.getLevel2Rate() != null
                    ? override.getLevel2Rate() : config.getLevel2Rate();

            for (Map.Entry<Integer, Long> entry : promoters.entrySet()) {
                int level = entry.getKey();
                if (level > levelCount) {
                    continue;
                }
                BigDecimal rate = level == 1 ? level1Rate : level2Rate;
                if (rate == null || rate.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                BigDecimal amount = baseAmount.multiply(rate)
                        .divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP);
                if (amount.compareTo(MIN_COMMISSION_AMOUNT) < 0) {
                    continue;
                }
                MchDistributionCommissionEntity commission = new MchDistributionCommissionEntity();
                commission.setMchId(order.getMchId());
                commission.setShopId(order.getShopId());
                commission.setOrderId(order.getId());
                commission.setOrderItemId(item.getId());
                commission.setOrderNo(order.getOrderNo());
                commission.setSpuId(sourceSpuId);
                commission.setSkuId(item.getSkuId());
                commission.setSpuName(StrUtil.blankToDefault(item.getSpuName(), ""));
                commission.setSkuName(StrUtil.blankToDefault(item.getSkuName(), ""));
                commission.setSpuMainImage(StrUtil.blankToDefault(item.getSpuMainImage(), ""));
                commission.setPromoterMemberId(entry.getValue());
                commission.setInviteeMemberId(order.getMemberId());
                commission.setLevel(level);
                commission.setCommissionType(Integer.valueOf(
                        DistributionCommissionTypeEnum.NORMAL.getValue()));
                commission.setBaseAmount(baseAmount);
                commission.setRate(rate);
                commission.setAmount(amount);
                commission.setStatus(DistributionCommissionStatusEnum.WAIT_ORDER.getValue());
                commission.setFreezeDays(config.getFreezeDays() == null ? 0 : config.getFreezeDays());
                commission.setRemark("");
                try {
                    commission.insert();
                } catch (DuplicateKeyException ignored) {
                    // 唯一键兜底重复下单回调
                }
            }
        }

        // 订单漏斗事件按推广员各记一条，金额取订单实付
        BigDecimal eventAmount = order.getFinalAmount() == null
                ? BigDecimal.ZERO : order.getFinalAmount();
        for (Map.Entry<Integer, Long> entry : promoters.entrySet()) {
            this.recordEvent(order.getShopId(), order.getMchId(), entry.getValue(),
                    order.getMemberId(), DistributionEventTypeEnum.ORDER,
                    order.getId(), order.getOrderNo(), eventAmount);
        }
    }

    /**
     * 订单完成时激活佣金
     */
    @Transactional(rollbackFor = Exception.class)
    public void activateForOrder(OrderEntity order) {
        if (order == null) {
            return;
        }
        List<MchDistributionCommissionEntity> commissions = commissionRepo.listByOrderIdAndType(
                order.getId(), Integer.valueOf(DistributionCommissionTypeEnum.NORMAL.getValue()));
        if (commissions.isEmpty()) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        Set<Long> promoterIds = new HashSet<>();
        for (MchDistributionCommissionEntity commission : commissions) {
            if (!DistributionCommissionStatusEnum.WAIT_ORDER.getValue().equals(commission.getStatus())) {
                continue;
            }
            int freezeDays = commission.getFreezeDays() == null ? 0 : Math.max(commission.getFreezeDays(), 0);
            boolean activated = commissionRepo.lambdaUpdate()
                    .eq(MchDistributionCommissionEntity::getId, commission.getId())
                    .eq(MchDistributionCommissionEntity::getStatus, DistributionCommissionStatusEnum.WAIT_ORDER.getValue())
                    .set(MchDistributionCommissionEntity::getStatus, DistributionCommissionStatusEnum.PENDING.getValue())
                    .set(MchDistributionCommissionEntity::getAvailableTime, now.plusDays(freezeDays))
                    .update();
            if (activated) {
                promoterIds.add(commission.getPromoterMemberId());
            }
        }
        // 完成事件只在首次激活时记录
        boolean completedEventExists = eventRepo.listByOrderId(order.getId()).stream()
                .anyMatch(event -> DistributionEventTypeEnum.COMPLETE.getValue()
                        .equals(event.getEventType()));
        if (!completedEventExists) {
            BigDecimal amount = order.getFinalAmount() == null
                    ? BigDecimal.ZERO : order.getFinalAmount();
            for (Long promoterId : promoterIds) {
                this.recordEvent(order.getShopId(), order.getMchId(), promoterId,
                        order.getMemberId(), DistributionEventTypeEnum.COMPLETE,
                        order.getId(), order.getOrderNo(), amount);
            }
        }
    }

    /**
     * 订单关闭时取消尚未生效的佣金
     */
    @Transactional(rollbackFor = Exception.class)
    public void cancelForOrder(Long orderId) {
        if (orderId == null) {
            return;
        }
        List<MchDistributionCommissionEntity> commissions = commissionRepo.listByOrderId(orderId);
        for (MchDistributionCommissionEntity commission : commissions) {
            if (!DistributionCommissionStatusEnum.WAIT_ORDER.getValue().equals(commission.getStatus())) {
                continue;
            }
            commissionRepo.lambdaUpdate()
                    .eq(MchDistributionCommissionEntity::getId, commission.getId())
                    .eq(MchDistributionCommissionEntity::getStatus, DistributionCommissionStatusEnum.WAIT_ORDER.getValue())
                    .set(MchDistributionCommissionEntity::getStatus, DistributionCommissionStatusEnum.CANCELED.getValue())
                    .set(MchDistributionCommissionEntity::getRemark, "订单关闭取消佣金")
                    .update();
        }
    }

    /**
     * 退款成功后冲减或追回佣金
     */
    @Transactional(rollbackFor = Exception.class)
    public void adjustForRefund(OrderEntity order, OrderRefundEntity refund) {
        if (order == null) {
            return;
        }
        List<MchDistributionCommissionEntity> snapshot = commissionRepo.listByOrderIdAndType(
                order.getId(), Integer.valueOf(DistributionCommissionTypeEnum.NORMAL.getValue()));
        if (snapshot.isEmpty()) {
            return;
        }

        // 退款与打款统一按“推广员佣金 -> 打款批次”的顺序加锁，避免状态快照覆盖和死锁。
        List<Long> promoterIds = snapshot.stream()
                .map(MchDistributionCommissionEntity::getPromoterMemberId)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
        Map<Long, List<MchDistributionCommissionEntity>> lockedByPromoter = new HashMap<>();
        for (Long promoterId : promoterIds) {
            lockedByPromoter.put(promoterId,
                    commissionRepo.listByPromoterForUpdate(order.getShopId(), promoterId));
        }
        List<MchDistributionCommissionEntity> commissions = lockedByPromoter.values().stream()
                .flatMap(List::stream)
                .filter(commission -> order.getId().equals(commission.getOrderId()))
                .filter(commission -> Integer.valueOf(DistributionCommissionTypeEnum.NORMAL.getValue())
                        .equals(commission.getCommissionType()))
                .sorted((left, right) -> left.getId().compareTo(right.getId()))
                .collect(Collectors.toList());
        if (commissions.isEmpty()) {
            return;
        }

        List<Long> payoutIds = commissions.stream()
                .filter(commission -> DistributionCommissionStatusEnum.PAYING.getValue().equals(commission.getStatus()))
                .map(MchDistributionCommissionEntity::getPayoutId)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
        Map<Long, MchDistributionPayoutEntity> payoutMap = new HashMap<>();
        for (Long payoutId : payoutIds) {
            MchDistributionPayoutEntity payout = payoutRepo.findOneByIdForUpdate(payoutId);
            if (payout != null) {
                payoutMap.put(payoutId, payout);
            }
        }

        BigDecimal ratio = this.refundRatio(order, refund);
        Set<Long> affectedPromoterIds = new HashSet<>();
        for (MchDistributionCommissionEntity commission : commissions) {
            affectedPromoterIds.add(commission.getPromoterMemberId());
            BigDecimal amount = commission.getAmount() == null
                    ? BigDecimal.ZERO : commission.getAmount();
            BigDecimal base = commission.getBaseAmount() == null
                    ? BigDecimal.ZERO : commission.getBaseAmount();
            BigDecimal remainAmount = amount.multiply(BigDecimal.ONE.subtract(ratio))
                    .setScale(2, RoundingMode.HALF_UP);
            BigDecimal remainBase = base.multiply(BigDecimal.ONE.subtract(ratio))
                    .setScale(2, RoundingMode.HALF_UP);

            String status = commission.getStatus();
            if (DistributionCommissionStatusEnum.WAIT_ORDER.getValue().equals(status)
                    || DistributionCommissionStatusEnum.PENDING.getValue().equals(status)) {
                this.applyRefundToUnpaid(commission, remainBase, remainAmount);
            } else if (DistributionCommissionStatusEnum.PAYING.getValue().equals(status)) {
                MchDistributionPayoutEntity payout = payoutMap.get(commission.getPayoutId());
                if (payout == null) {
                    throw new BaseException("分销打款批次不存在，无法冲减佣金");
                }
                if (DistributionPayoutStatusEnum.PENDING.getValue().equals(payout.getStatus())
                        || DistributionPayoutStatusEnum.CANCELED.getValue().equals(payout.getStatus())) {
                    this.cancelPayingPayout(commission, payout,
                            lockedByPromoter.get(commission.getPromoterMemberId()));
                    this.applyRefundToUnpaid(commission, remainBase, remainAmount);
                } else if (DistributionPayoutStatusEnum.PAID.getValue().equals(payout.getStatus())) {
                    // 已打款佣金不追回，退款只记录事件，不再生成负向佣金。
                    commission.setStatus(DistributionCommissionStatusEnum.SETTLED.getValue());
                    commission.updateById();
                } else {
                    throw new BaseException("分销打款批次状态异常，无法冲减佣金");
                }
            } else if (DistributionCommissionStatusEnum.SETTLED.getValue().equals(status)) {
                // 已结算佣金不因后续退款追回。
            }
        }
        BigDecimal businessRefundAmount = (order.getFinalAmount() == null
                ? BigDecimal.ZERO : order.getFinalAmount()).multiply(ratio).setScale(2, RoundingMode.HALF_UP);
        boolean refundEventExists = eventRepo.listByOrderId(order.getId()).stream()
                .anyMatch(event -> DistributionEventTypeEnum.REFUND.getValue()
                        .equals(event.getEventType()));
        if (!refundEventExists) {
            for (Long promoterId : affectedPromoterIds) {
                this.recordEvent(order.getShopId(), order.getMchId(), promoterId,
                        order.getMemberId(), DistributionEventTypeEnum.REFUND,
                        order.getId(), order.getOrderNo(), businessRefundAmount);
            }
        }
    }

    // ================================================================================
    // 打款
    // ================================================================================

    /**
     * 商家可打款佣金分组
     */
    public List<DistributionPayoutGroupVo> availableGroups(Long shopId) {
        List<MchDistributionCommissionEntity> commissions = this.availableCommissions(shopId, null);
        Map<Long, List<MchDistributionCommissionEntity>> grouped = commissions.stream()
                .collect(Collectors.groupingBy(MchDistributionCommissionEntity::getPromoterMemberId,
                        LinkedHashMap::new, Collectors.toList()));
        if (grouped.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> memberIds = grouped.keySet();
        Map<Long, MemberEntity> memberMap = memberRepo.findListByIds(memberIds).stream()
                .collect(Collectors.toMap(MemberEntity::getId, Function.identity(), (left, right) -> left));
        List<DistributionPayoutGroupVo> result = new ArrayList<>();
        for (Map.Entry<Long, List<MchDistributionCommissionEntity>> entry : grouped.entrySet()) {
            BigDecimal amount = entry.getValue().stream()
                    .map(MchDistributionCommissionEntity::getAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            DistributionPayoutGroupVo vo = new DistributionPayoutGroupVo();
            vo.setPromoterMemberId(entry.getKey());
            vo.setAmount(amount);
            vo.setCommissionCount((long) entry.getValue().size());
            MemberEntity member = memberMap.get(entry.getKey());
            if (member != null) {
                vo.setPromoterNickname(StrUtil.blankToDefault(member.getNickname(), member.getAccount()));
                vo.setPromoterAvatar(member.getAvatar());
            }
            result.add(vo);
        }
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public MchDistributionPayoutEntity createPayout(Long shopId, Long mchId, Long promoterMemberId,
                                                    List<Long> commissionIds, String remark, String operator) {
        MchDistributionConfigEntity config = configRepo.findByShopId(shopId);
        List<MchDistributionCommissionEntity> commissions = commissionRepo
                .listByPromoterForUpdate(shopId, promoterMemberId)
                .stream()
                .filter(commission -> DistributionCommissionStatusEnum.PENDING.getValue().equals(commission.getStatus()))
                .filter(commission -> commission.getAvailableTime() != null
                        && !commission.getAvailableTime().isAfter(LocalDateTime.now()))
                .filter(commission -> {
                    OrderEntity order = orderRepo.findOneById(commission.getOrderId());
                    return order != null
                            && OrderStatusEnum.COMPLETED.getValue().equals(order.getStatus())
                            && (order.getRefundStatus() == null || "0".equals(order.getRefundStatus()));
                })
                .collect(Collectors.toList());
        if (commissionIds != null && !commissionIds.isEmpty()) {
            Set<Long> ids = new HashSet<>(commissionIds);
            commissions = commissions.stream()
                    .filter(commission -> ids.contains(commission.getId()))
                    .collect(Collectors.toList());
        }
        if (commissions.isEmpty()) {
            throw new BaseException("当前没有可打款佣金");
        }
        BigDecimal amount = commissions.stream()
                .map(MchDistributionCommissionEntity::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BaseException("可打款佣金必须大于0");
        }
        BigDecimal minPayout = config == null || config.getMinPayoutAmount() == null
                ? BigDecimal.ZERO : config.getMinPayoutAmount();
        if (amount.compareTo(minPayout) < 0) {
            throw new BaseException("打款金额低于最低打款金额 " + minPayout.toPlainString());
        }

        MchDistributionPayoutEntity payout = new MchDistributionPayoutEntity();
        payout.setMchId(mchId);
        payout.setShopId(shopId);
        payout.setPromoterMemberId(promoterMemberId);
        payout.setPayoutNo(idService.nextEncodedId());
        payout.setAmount(amount);
        payout.setCommissionCount(commissions.size());
        payout.setStatus(DistributionPayoutStatusEnum.PENDING.getValue());
        payout.setPayMethod("offline");
        payout.setTransactionNo("");
        payout.setProof("");
        payout.setRemark(StrUtil.blankToDefault(remark, ""));
        payout.insert();

        for (MchDistributionCommissionEntity commission : commissions) {
            commission.setStatus(DistributionCommissionStatusEnum.PAYING.getValue());
            commission.setPayoutId(payout.getId());
            commission.updateById();
        }
        return payout;
    }

    @Transactional(rollbackFor = Exception.class)
    public void confirmPayout(Long shopId, Long payoutId, String transactionNo,
                              String proof, String remark) {
        MchDistributionPayoutEntity snapshot = payoutRepo.findOneById(payoutId);
        if (snapshot == null) {
            throw new BaseException("打款批次不存在");
        }
        if (!Objects.equals(snapshot.getShopId(), shopId)) {
            throw new BaseException("打款批次不属于当前店铺");
        }
        // 与退款冲减保持相同锁顺序：先锁推广员佣金，再锁打款批次。
        List<MchDistributionCommissionEntity> promoterCommissions =
                commissionRepo.listByPromoterForUpdate(shopId, snapshot.getPromoterMemberId());
        MchDistributionPayoutEntity payout = payoutRepo.findOneByIdForUpdate(payoutId);
        if (payout == null) {
            throw new BaseException("打款批次不存在");
        }
        if (!Objects.equals(payout.getShopId(), shopId)) {
            throw new BaseException("打款批次不属于当前店铺");
        }
        if (!DistributionPayoutStatusEnum.PENDING.getValue().equals(payout.getStatus())) {
            throw new BaseException("仅待打款批次可以确认");
        }
        LocalDateTime now = LocalDateTime.now();
        payout.setStatus(DistributionPayoutStatusEnum.PAID.getValue());
        payout.setTransactionNo(StrUtil.blankToDefault(transactionNo, ""));
        payout.setProof(StrUtil.blankToDefault(proof, ""));
        payout.setRemark(StrUtil.blankToDefault(remark, payout.getRemark()));
        payout.setPaidTime(now);
        payout.updateById();

        for (MchDistributionCommissionEntity commission : promoterCommissions) {
            if (!payoutId.equals(commission.getPayoutId())
                    || !DistributionCommissionStatusEnum.PAYING.getValue().equals(commission.getStatus())) {
                continue;
            }
            commission.setStatus(DistributionCommissionStatusEnum.SETTLED.getValue());
            commission.setSettledTime(now);
            commission.updateById();
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancelPayout(Long shopId, Long payoutId) {
        MchDistributionPayoutEntity snapshot = payoutRepo.findOneById(payoutId);
        if (snapshot == null) {
            throw new BaseException("打款批次不存在");
        }
        if (!Objects.equals(snapshot.getShopId(), shopId)) {
            throw new BaseException("打款批次不属于当前店铺");
        }
        List<MchDistributionCommissionEntity> promoterCommissions =
                commissionRepo.listByPromoterForUpdate(shopId, snapshot.getPromoterMemberId());
        MchDistributionPayoutEntity payout = payoutRepo.findOneByIdForUpdate(payoutId);
        if (payout == null) {
            throw new BaseException("打款批次不存在");
        }
        if (!Objects.equals(payout.getShopId(), shopId)) {
            throw new BaseException("打款批次不属于当前店铺");
        }
        if (!DistributionPayoutStatusEnum.PENDING.getValue().equals(payout.getStatus())) {
            throw new BaseException("仅待打款批次可以取消");
        }
        payout.setStatus(DistributionPayoutStatusEnum.CANCELED.getValue());
        payout.updateById();
        for (MchDistributionCommissionEntity commission : promoterCommissions) {
            if (!payoutId.equals(commission.getPayoutId())
                    || !DistributionCommissionStatusEnum.PAYING.getValue().equals(commission.getStatus())) {
                continue;
            }
            commission.setStatus(DistributionCommissionStatusEnum.PENDING.getValue());
            commission.setPayoutId(null);
            commission.updateById();
        }
    }

    // ================================================================================
    // 平台只读总览
    // ================================================================================

    public AdminDistributionOverviewVo platformOverview(LocalDateTime start, LocalDateTime end) {
        LambdaQueryWrapper<MchDistributionCommissionEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(start != null, MchDistributionCommissionEntity::getCreateTime, start)
                .le(end != null, MchDistributionCommissionEntity::getCreateTime, end);
        List<MchDistributionCommissionEntity> commissions = commissionRepo.list(wrapper);

        AdminDistributionOverviewVo vo = new AdminDistributionOverviewVo();
        Set<Long> shopIds = new HashSet<>();
        Set<Long> promoterIds = new HashSet<>();
        Map<Long, Long> orderShopMap = new HashMap<>();
        Map<Long, DistributionMerchantRankVo> rankMap = new HashMap<>();
        LocalDateTime now = LocalDateTime.now();
        for (MchDistributionCommissionEntity commission : commissions) {
            BigDecimal amount = commission.getAmount() == null
                    ? BigDecimal.ZERO : commission.getAmount();
            String status = commission.getStatus();
            if (!DistributionCommissionStatusEnum.CANCELED.getValue().equals(status)) {
                vo.setTotalCommission(vo.getTotalCommission().add(amount));
            }
            if (DistributionCommissionStatusEnum.SETTLED.getValue().equals(status)) {
                vo.setSettledCommission(vo.getSettledCommission().add(amount));
            } else if (DistributionCommissionStatusEnum.PENDING.getValue().equals(status)
                    && commission.getAvailableTime() != null
                    && !commission.getAvailableTime().isAfter(now)) {
                vo.setAvailableCommission(vo.getAvailableCommission().add(amount));
            } else if (!DistributionCommissionStatusEnum.CANCELED.getValue().equals(status)) {
                vo.setPendingCommission(vo.getPendingCommission().add(amount));
            }
            if (commission.getShopId() != null) {
                shopIds.add(commission.getShopId());
                DistributionMerchantRankVo rank = rankMap.computeIfAbsent(commission.getShopId(), key -> {
                    DistributionMerchantRankVo item = new DistributionMerchantRankVo();
                    item.setShopId(key);
                    return item;
                });
                rank.setCommissionAmount(rank.getCommissionAmount().add(amount));
            }
            if (commission.getPromoterMemberId() != null) {
                promoterIds.add(commission.getPromoterMemberId());
            }
            if (commission.getOrderId() != null && commission.getShopId() != null) {
                orderShopMap.putIfAbsent(commission.getOrderId(), commission.getShopId());
            }
        }
        vo.setMerchantCount((long) shopIds.size());
        vo.setPromoterCount((long) promoterIds.size());
        vo.setOrderCount((long) orderShopMap.size());
        vo.setInviteeCount(relationRepo.count());

        // 订单金额只按订单主表统计一次，避免一级/二级佣金重复累加基数。
        if (!orderShopMap.isEmpty()) {
            Map<Long, BigDecimal> orderAmountMap = orderRepo.findListByIds(orderShopMap.keySet()).stream()
                    .collect(Collectors.toMap(OrderEntity::getId,
                            order -> order.getFinalAmount() == null
                                    ? BigDecimal.ZERO : order.getFinalAmount(),
                            (left, right) -> left));
            vo.setOrderAmount(orderAmountMap.values().stream()
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            for (Map.Entry<Long, Long> entry : orderShopMap.entrySet()) {
                DistributionMerchantRankVo rank = rankMap.get(entry.getValue());
                if (rank == null) {
                    continue;
                }
                rank.setOrderCount(rank.getOrderCount() + 1);
                rank.setOrderAmount(rank.getOrderAmount().add(
                        orderAmountMap.getOrDefault(entry.getKey(), BigDecimal.ZERO)));
            }
        }

        if (!rankMap.isEmpty()) {
            Map<Long, ShopEntity> shopMap = shopRepo.findListByIds(rankMap.keySet()).stream()
                    .collect(Collectors.toMap(ShopEntity::getId, Function.identity(), (left, right) -> left));
            for (DistributionMerchantRankVo rank : rankMap.values()) {
                ShopEntity shop = shopMap.get(rank.getShopId());
                rank.setShopName(shop == null ? "" : shop.getShopName());
                rank.setPromoterCount((long) relationRepo.listByShopId(rank.getShopId())
                        .stream().map(relation -> relation.getPromoterMemberId())
                        .distinct().count());
            }
            vo.setMerchantRanks(rankMap.values().stream()
                    .sorted((left, right) -> right.getCommissionAmount()
                            .compareTo(left.getCommissionAmount()))
                    .limit(20)
                    .collect(Collectors.toList()));
        }
        return vo;
    }

    // ================================================================================
    // 内部方法
    // ================================================================================

    private List<BigDecimal> allocateItemBases(OrderEntity order, List<OrderItemEntity> items) {
        BigDecimal total = order.getTotalAmount() == null ? BigDecimal.ZERO : order.getTotalAmount();
        BigDecimal discount = order.getDiscountAmount() == null
                ? BigDecimal.ZERO : order.getDiscountAmount();
        BigDecimal freightAmount = order.getFreightAmount() == null
                ? BigDecimal.ZERO : order.getFreightAmount();
        BigDecimal finalAmount = order.getFinalAmount() == null
                ? total.subtract(discount) : order.getFinalAmount();
        // 运费不参与分销佣金分摊，佣金基数为优惠后的商品净额。
        finalAmount = finalAmount.subtract(freightAmount).max(BigDecimal.ZERO);

        List<BigDecimal> bases = new ArrayList<>(items.size());
        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            for (OrderItemEntity item : items) {
                bases.add(item.getTotalPrice() == null ? BigDecimal.ZERO : item.getTotalPrice());
            }
            return bases;
        }
        BigDecimal allocated = BigDecimal.ZERO;
        for (int i = 0; i < items.size(); i++) {
            OrderItemEntity item = items.get(i);
            BigDecimal itemTotal = item.getTotalPrice() == null ? BigDecimal.ZERO : item.getTotalPrice();
            if (i == items.size() - 1) {
                bases.add(finalAmount.subtract(allocated).max(BigDecimal.ZERO)
                        .setScale(2, RoundingMode.HALF_UP));
            } else {
                BigDecimal base = itemTotal.subtract(
                                discount.multiply(itemTotal).divide(total, 2, RoundingMode.HALF_UP))
                        .max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
                bases.add(base);
                allocated = allocated.add(base);
            }
        }
        return bases;
    }

    private Map<Long, Long> buildSourceSpuMap(OrderEntity order, List<OrderItemEntity> items) {
        Set<Long> spuIds = items.stream().map(OrderItemEntity::getSpuId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        if (spuIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, Long> result = new HashMap<>();
        if (OrderTypeEnum.SECKILL.equalsValue(order.getOrderType())) {
            for (SeckillSpuEntity spu : seckillSpuRepo.findListByIds(spuIds)) {
                result.put(spu.getId(), spu.getSpuId());
            }
        } else if (OrderTypeEnum.GROUP_BUY.equalsValue(order.getOrderType())) {
            for (GroupBuySpuEntity spu : groupBuySpuRepo.findListByIds(spuIds)) {
                result.put(spu.getId(), spu.getSpuId());
            }
        }
        return result;
    }

    private BigDecimal refundRatio(OrderEntity order, OrderRefundEntity refund) {
        if (refund == null) {
            return BigDecimal.ONE;
        }
        // Demo 订单业务金额与实付金额不同，但退款任务始终按实际支付全额退款。
        // 用退款单支付总额作分母，既能让 1 分全额退款得到比例 1，也兼容未来的部分退款。
        BigDecimal paidAmount = refund.getTotalAmount();
        if (paidAmount == null || paidAmount.compareTo(BigDecimal.ZERO) <= 0) {
            paidAmount = order.getFinalAmount();
        }
        if (paidAmount == null || paidAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ONE;
        }
        BigDecimal refundAmount = refund.getRefundAmount() == null ? paidAmount : refund.getRefundAmount();
        if (refundAmount.compareTo(paidAmount) >= 0) {
            return BigDecimal.ONE;
        }
        return refundAmount.divide(paidAmount, 6, RoundingMode.HALF_UP);
    }

    private void applyRefundToUnpaid(MchDistributionCommissionEntity commission,
                                     BigDecimal remainBase, BigDecimal remainAmount) {
        if (remainAmount.compareTo(MIN_COMMISSION_AMOUNT) < 0) {
            commission.setStatus(DistributionCommissionStatusEnum.CANCELED.getValue());
            commission.setBaseAmount(BigDecimal.ZERO);
            commission.setAmount(BigDecimal.ZERO);
            commission.setRemark("退款后佣金取消");
        } else {
            commission.setBaseAmount(remainBase);
            commission.setAmount(remainAmount);
            commission.setRemark("退款后佣金冲减");
        }
        commission.updateById();
    }

    private void cancelPayingPayout(MchDistributionCommissionEntity commission,
                                    MchDistributionPayoutEntity payout,
                                    List<MchDistributionCommissionEntity> promoterCommissions) {
        if (DistributionPayoutStatusEnum.PENDING.getValue().equals(payout.getStatus())) {
            payout.setStatus(DistributionPayoutStatusEnum.CANCELED.getValue());
            payout.setRemark("订单退款自动取消");
            payout.updateById();
        }
        // 整批回退，避免同一批次内其他佣金停留在“打款中”。
        for (MchDistributionCommissionEntity item : promoterCommissions) {
            if (!payout.getId().equals(item.getPayoutId())
                    || !DistributionCommissionStatusEnum.PAYING.getValue().equals(item.getStatus())) {
                continue;
            }
            item.setStatus(DistributionCommissionStatusEnum.PENDING.getValue());
            item.setPayoutId(null);
            item.updateById();
        }
    }

    private List<MchDistributionCommissionEntity> availableCommissions(Long shopId, Long promoterMemberId) {
        LambdaQueryWrapper<MchDistributionCommissionEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MchDistributionCommissionEntity::getShopId, shopId)
                .eq(MchDistributionCommissionEntity::getStatus,
                        DistributionCommissionStatusEnum.PENDING.getValue())
                .le(MchDistributionCommissionEntity::getAvailableTime, LocalDateTime.now());
        if (promoterMemberId != null) {
            wrapper.eq(MchDistributionCommissionEntity::getPromoterMemberId, promoterMemberId);
        }
        List<MchDistributionCommissionEntity> list = commissionRepo.list(wrapper);
        // 退款/售后中的订单不进入打款，避免刚打款就追回。
        return list.stream().filter(commission -> {
            OrderEntity order = orderRepo.findOneById(commission.getOrderId());
            return order != null
                    && OrderStatusEnum.COMPLETED.getValue().equals(order.getStatus())
                    && (order.getRefundStatus() == null || "0".equals(order.getRefundStatus()));
        }).collect(Collectors.toList());
    }

    private void recordEvent(Long shopId, Long mchId, Long promoterMemberId, Long inviteeMemberId,
                             DistributionEventTypeEnum eventType, Long orderId,
                             String orderNo, BigDecimal amount) {
        MchDistributionEventEntity event = new MchDistributionEventEntity();
        event.setMchId(mchId);
        event.setShopId(shopId);
        event.setPromoterMemberId(promoterMemberId);
        event.setInviteeMemberId(inviteeMemberId);
        event.setEventType(eventType.getValue());
        event.setOrderId(orderId);
        event.setOrderNo(StrUtil.blankToDefault(orderNo, ""));
        event.setAmount(amount == null ? BigDecimal.ZERO : amount);
        event.setEventTime(LocalDateTime.now());
        eventRepo.insertIdempotent(event);
    }
}
