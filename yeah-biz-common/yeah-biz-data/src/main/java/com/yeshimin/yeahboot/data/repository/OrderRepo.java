package com.yeshimin.yeahboot.data.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.common.enums.OrderStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.OrderTypeEnum;
import com.yeshimin.yeahboot.data.common.enums.RefundStatusEnum;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Repository
@RequiredArgsConstructor
public class OrderRepo extends BaseRepo<OrderMapper, OrderEntity> {

    private final OrderMapper orderMapper;

    /** 使用与导出明细完全相同的筛选条件在数据库汇总。 */
    public Map<String, Object> exportSummary(QueryWrapper<OrderEntity> wrapper) {
        wrapper.select("COUNT(*) AS orderCount",
                "COALESCE(SUM(final_amount), 0) AS finalAmount",
                "COALESCE(SUM(pay_amount), 0) AS payAmount",
                "COALESCE(SUM(discount_amount), 0) AS discountAmount",
                "COALESCE(SUM((SELECT SUM(COALESCE(r.real_refund_amount, r.refund_amount)) "
                        + "FROM s_order_refund r WHERE r.order_id = s_order.id AND r.refund_status = 'SUCCESS')), 0) AS refundAmount");
        return orderMapper.selectMaps(wrapper).get(0);
    }

    /**
     * findOneByOrderNo
     */
    public OrderEntity findOneByOrderNo(String orderNo) {
        return lambdaQuery().eq(OrderEntity::getOrderNo, orderNo).one();
    }

    /**
     * 锁定订单行，使模拟支付与取消/支付状态迁移串行化。
     */
    public OrderEntity findOneByIdForUpdate(Long id) {
        return lambdaQuery().eq(OrderEntity::getId, id).last("FOR UPDATE").one();
    }

    /**
     * 查询收货后已到成长值发放期限、且尚无订单完成成长值流水的候选订单。
     * 调用方按最后一页的 (receiveTime, id) 作为下一页游标，不使用 OFFSET。
     */
    public List<OrderEntity> findGrowthReleaseCandidates(LocalDateTime releaseBefore,
                                                         LocalDateTime afterReceiveTime,
                                                         Long afterId,
                                                         int limit) {
        return orderMapper.selectGrowthReleaseCandidates(releaseBefore, afterReceiveTime, afterId, limit,
                OrderStatusEnum.COMPLETED.getValue(), OrderStatusEnum.REFUND.getValue(),
                RefundStatusEnum.NONE.getValue(), RefundStatusEnum.REJECTED.getValue(), "ORDER_COMPLETE");
    }

    public List<String> findReferencedMemberAvatars(Collection<String> fileKeys) {
        if (fileKeys == null || fileKeys.isEmpty()) {
            return Collections.emptyList();
        }
        return lambdaQuery().select(OrderEntity::getMemberAvatar)
                .in(OrderEntity::getMemberAvatar, fileKeys).list().stream()
                .map(OrderEntity::getMemberAvatar).distinct().collect(Collectors.toList());
    }

    /**
     * countByOrderNo
     */
    public long countByOrderNo(String orderNo) {
        return lambdaQuery().eq(OrderEntity::getOrderNo, orderNo).count();
    }

    /**
     * countByStatus
     */
    public long countByStatus(Long userId, String status) {
        return lambdaQuery().eq(OrderEntity::getMemberId, userId).eq(OrderEntity::getStatus, status).count();
    }

    /**
     * countByMemberIdAndStatusList
     */
    public long countByMemberIdAndStatusList(Long memberId, List<String> statusList) {
        return lambdaQuery().eq(OrderEntity::getMemberId, memberId).in(OrderEntity::getStatus, statusList).count();
    }

    /**
     * 更新订单状态
     */
    public boolean updateStatus(Long orderId, String statusFrom, String statusTo) {
        int count = orderMapper.updateOrderStatus(orderId, statusFrom, statusTo);
        return count > 0;
    }

    /**
     * 原子完成订单签收并保存签收信息。
     */
    public boolean completeReceive(Long orderId, LocalDateTime receiveTime, String receiveRemark) {
        return lambdaUpdate()
                .eq(OrderEntity::getId, orderId)
                .eq(OrderEntity::getStatus, OrderStatusEnum.WAIT_RECEIVE.getValue())
                .set(OrderEntity::getStatus, OrderStatusEnum.COMPLETED.getValue())
                .set(OrderEntity::getReceiveTime, receiveTime)
                .set(OrderEntity::getReceiveRemark, receiveRemark)
                .update();
    }

    /**
     * 仅在订单尚未保存预支付ID时写入。
     */
    public boolean setPrepayIdIfAbsent(Long orderId, String prepayId) {
        return lambdaUpdate()
                .eq(OrderEntity::getId, orderId)
                .eq(OrderEntity::getStatus, OrderStatusEnum.WAIT_PAY.getValue())
                .and(wrapper -> wrapper.isNull(OrderEntity::getWxPrepayId)
                        .or().eq(OrderEntity::getWxPrepayId, ""))
                .set(OrderEntity::getWxPrepayId, prepayId)
                .update();
    }

    /**
     * 仅在订单尚未保存H5支付链接时写入。
     */
    public boolean setH5UrlIfAbsent(Long orderId, String h5Url) {
        return lambdaUpdate()
                .eq(OrderEntity::getId, orderId)
                .eq(OrderEntity::getStatus, OrderStatusEnum.WAIT_PAY.getValue())
                .and(wrapper -> wrapper.isNull(OrderEntity::getWxH5Url)
                        .or().eq(OrderEntity::getWxH5Url, ""))
                .set(OrderEntity::getWxH5Url, h5Url)
                .update();
    }

    /**
     * 固化首次发起支付时使用的支付方式。
     */
    public boolean setPaymentMethodIfAbsent(Long orderId, String paymentMethod, String tradeType) {
        return lambdaUpdate()
                .eq(OrderEntity::getId, orderId)
                .eq(OrderEntity::getStatus, OrderStatusEnum.WAIT_PAY.getValue())
                .and(wrapper -> wrapper.isNull(OrderEntity::getPaymentMethod)
                        .or().eq(OrderEntity::getPaymentMethod, ""))
                .set(OrderEntity::getPaymentMethod, paymentMethod)
                .set(OrderEntity::getPaymentTradeType, tradeType)
                .update();
    }

    /**
     * 更新订单状态
     * 场景：取消/关闭订单
     * 逻辑：先更新主要状态，再更新次要信息
     */
    public boolean updateStatus2(Long orderId, String statusFrom, String statusTo, LocalDateTime closeTime, String closeReason) {
        int count = orderMapper.updateOrderStatus(orderId, statusFrom, statusTo);
        if (count == 0) {
            return false;
        }

        LambdaUpdateWrapper<OrderEntity> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(OrderEntity::getId, orderId)
                .set(OrderEntity::getCloseTime, closeTime)
                .set(OrderEntity::getCloseReason, closeReason);
        super.update(updateWrapper);

        return true;
    }

    /**
     * 更新退款状态
     */
    public boolean updateRefundStatus(Long orderId, String statusFrom, String statusTo) {
        int count = orderMapper.updateRefundStatus(orderId, statusFrom, statusTo);
        return count > 0;
    }

    /**
     * 原子确认退款成功。
     */
    public boolean completeRefund(Long orderId, String summary, LocalDateTime successTime) {
        return lambdaUpdate()
                .eq(OrderEntity::getId, orderId)
                .eq(OrderEntity::getStatus, OrderStatusEnum.REFUND.getValue())
                .eq(OrderEntity::getRefundStatus, RefundStatusEnum.PROCESSING.getValue())
                .set(OrderEntity::getRefundStatus, RefundStatusEnum.SUCCESS.getValue())
                .set(OrderEntity::getRefundSummary, summary)
                .set(OrderEntity::getRefundSuccessTime, successTime)
                .update();
    }

    /**
     * 更新退款处理中的订单退款状态。
     */
    public boolean updateProcessingRefundStatus(Long orderId, String refundStatus, String summary,
                                                LocalDateTime successTime) {
        return lambdaUpdate()
                .eq(OrderEntity::getId, orderId)
                .eq(OrderEntity::getStatus, OrderStatusEnum.REFUND.getValue())
                .eq(OrderEntity::getRefundStatus, RefundStatusEnum.PROCESSING.getValue())
                .set(OrderEntity::getRefundStatus, refundStatus)
                .set(OrderEntity::getRefundSummary, summary)
                .set(successTime != null, OrderEntity::getRefundSuccessTime, successTime)
                .update();
    }

    /**
     * 退款结果未知时保持处理中，仅写入人工核对提示。
     */
    public boolean updateProcessingRefundSummary(Long orderId, String summary) {
        return lambdaUpdate()
                .eq(OrderEntity::getId, orderId)
                .eq(OrderEntity::getStatus, OrderStatusEnum.REFUND.getValue())
                .eq(OrderEntity::getRefundStatus, RefundStatusEnum.PROCESSING.getValue())
                .set(OrderEntity::getRefundSummary, summary)
                .update();
    }

    /**
     * findIdListForPayExpired
     * 匹配条件：
     * 1.订单状态为【待付款】
     * 2.已经到达付款超时时间
     */
    public List<OrderEntity> findIdListForPayExpired() {
        return lambdaQuery().select(OrderEntity::getId)
                .eq(OrderEntity::getStatus, OrderStatusEnum.WAIT_PAY.getValue())
                // 秒杀订单由专用任务处理，普通和拼团订单共用该超时关闭流程。
                .in(OrderEntity::getOrderType, OrderTypeEnum.NORMAL.getValue(), OrderTypeEnum.GROUP_BUY.getValue())
                .le(OrderEntity::getPayExpireTime, LocalDateTime.now())
                .list();
    }

    /**
     * findIdListForReceiveExpired
     * 自动确认收货
     * 匹配条件：
     * 1.订单状态为【待收货】
     * 2.已经到达签收超时时间
     */
    public List<OrderEntity> findIdListForReceiveExpired() {
        return lambdaQuery().select(OrderEntity::getId)
                .eq(OrderEntity::getStatus, OrderStatusEnum.WAIT_RECEIVE.getValue())
                .le(OrderEntity::getReceiveExpireTime, LocalDateTime.now())
                .list();
    }

    /**
     * 更新为已评价
     */
    public boolean updateIsReviewed(Long orderId) {
        return lambdaUpdate().eq(OrderEntity::getId, orderId).set(OrderEntity::getIsReviewed, true).update();
    }

    /**
     * 将未评价订单原子更新为已评价。
     */
    public boolean updateIsReviewedIfNotReviewed(Long orderId) {
        return lambdaUpdate()
                .eq(OrderEntity::getId, orderId)
                .eq(OrderEntity::getIsReviewed, false)
                .set(OrderEntity::getIsReviewed, true)
                .update();
    }
}
