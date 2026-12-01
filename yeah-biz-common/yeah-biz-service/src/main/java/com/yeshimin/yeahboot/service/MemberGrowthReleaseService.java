package com.yeshimin.yeahboot.service;

import com.yeshimin.yeahboot.data.common.enums.OrderStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.RefundStatusEnum;
import com.yeshimin.yeahboot.data.common.properties.MemberGrowthProperties;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 订单成长值到期发放服务。
 * <p>候选查询不开启事务；每一单在独立事务内锁行复查后发放，异常单不会阻断后续订单。</p>
 */
@Slf4j
@Service
public class MemberGrowthReleaseService {

    static final int BATCH_SIZE = 200;

    private final OrderRepo orderRepo;
    private final MemberGrowthService memberGrowthService;
    private final MemberGrowthProperties memberGrowthProperties;
    private final TransactionTemplate transactionTemplate;

    public MemberGrowthReleaseService(OrderRepo orderRepo,
                                      MemberGrowthService memberGrowthService,
                                      MemberGrowthProperties memberGrowthProperties,
                                      PlatformTransactionManager transactionManager) {
        this.orderRepo = orderRepo;
        this.memberGrowthService = memberGrowthService;
        this.memberGrowthProperties = memberGrowthProperties;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /**
     * 扫描并发放当前已到期的订单成长值。
     */
    public List<ReleaseItem> releaseDueOrders() {
        return this.releaseDueOrders(LocalDateTime.now(), null);
    }

    /**
     * 扫描到期订单，并在每页查询前续租分布式锁；锁失效时立即停止，避免与其他节点重叠扫描。
     */
    public List<ReleaseItem> releaseDueOrders(Runnable lockRenewer) {
        return this.releaseDueOrders(LocalDateTime.now(), lockRenewer);
    }

    /**
     * 使用指定时间计算到期边界，便于确定性测试。
     */
    List<ReleaseItem> releaseDueOrders(LocalDateTime now) {
        return this.releaseDueOrders(now, null);
    }

    List<ReleaseItem> releaseDueOrders(LocalDateTime now, Runnable lockRenewer) {
        LocalDateTime releaseBefore = now.minusDays(this.memberGrowthProperties.getReleaseDelayDays());
        LocalDateTime afterReceiveTime = null;
        Long afterId = null;
        List<ReleaseItem> results = new ArrayList<>();

        while (true) {
            if (lockRenewer != null) {
                lockRenewer.run();
            }
            List<OrderEntity> candidates = this.orderRepo.findGrowthReleaseCandidates(
                    releaseBefore, afterReceiveTime, afterId, BATCH_SIZE);
            if (candidates.isEmpty()) {
                break;
            }

            for (OrderEntity candidate : candidates) {
                results.add(this.releaseOne(candidate.getId(), releaseBefore));
            }

            // 游标按最后一页推进；失败单即使仍留在候选集中，也不会阻断本页之后的订单。
            OrderEntity last = candidates.get(candidates.size() - 1);
            afterReceiveTime = last.getReceiveTime();
            afterId = last.getId();
        }
        return results;
    }

    private ReleaseItem releaseOne(Long orderId, LocalDateTime releaseBefore) {
        long start = System.currentTimeMillis();
        try {
            boolean released = Boolean.TRUE.equals(this.transactionTemplate.execute(status ->
                    this.lockAndReleaseIfEligible(orderId, releaseBefore)));
            return new ReleaseItem(orderId, released ? ReleaseStatus.SUCCESS : ReleaseStatus.SKIPPED,
                    released ? "订单成长值已发放" : "订单不存在、尚未到期、成长值为零或状态不符合发放条件",
                    null, System.currentTimeMillis() - start);
        } catch (Exception e) {
            log.error("订单成长值到期发放失败，orderId={}", orderId, e);
            return new ReleaseItem(orderId, ReleaseStatus.FAILED, "订单成长值发放失败", e,
                    System.currentTimeMillis() - start);
        }
    }

    private boolean lockAndReleaseIfEligible(Long orderId, LocalDateTime releaseBefore) {
        OrderEntity order = this.orderRepo.findOneByIdForUpdate(orderId);
        if (!this.isEligible(order, releaseBefore)) {
            return false;
        }
        // 复用现有会员行锁与 (biz_type, biz_id) 唯一流水，重复任务或并发任务不会重复记账。
        this.memberGrowthService.grantForOrderComplete(order);
        return true;
    }

    private boolean isEligible(OrderEntity order, LocalDateTime releaseBefore) {
        if (order == null || order.getReceiveTime() == null || order.getReceiveTime().isAfter(releaseBefore)) {
            return false;
        }
        if (order.getFinalAmount() == null || order.getFinalAmount().longValue() <= 0L) {
            return false;
        }
        return (Objects.equals(order.getStatus(), OrderStatusEnum.COMPLETED.getValue())
                && Objects.equals(order.getRefundStatus(), RefundStatusEnum.NONE.getValue()))
                || (Objects.equals(order.getStatus(), OrderStatusEnum.REFUND.getValue())
                && Objects.equals(order.getRefundStatus(), RefundStatusEnum.REJECTED.getValue()));
    }

    @Getter
    @AllArgsConstructor
    public static class ReleaseItem {

        private final Long orderId;
        private final ReleaseStatus status;
        private final String message;
        private final Throwable error;
        private final long costMillis;
    }

    public enum ReleaseStatus {
        SUCCESS,
        SKIPPED,
        FAILED
    }
}
