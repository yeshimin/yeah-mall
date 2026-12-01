package com.yeshimin.yeahboot.app.service;

import com.yeshimin.yeahboot.app.common.properties.MockPaymentProperties;
import com.yeshimin.yeahboot.app.domain.vo.MockPayVo;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.common.enums.OrderStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.OrderTypeEnum;
import com.yeshimin.yeahboot.data.common.enums.PaymentMethodEnum;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import com.yeshimin.yeahboot.service.GroupBuyTradeService;
import com.yeshimin.yeahboot.service.OrderService;
import com.yeshimin.yeahboot.service.WxPayService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * 模拟支付：只允许开发/演示环境，不依赖微信OpenID、预支付或真实微信接口。
 */
@Service
@RequiredArgsConstructor
public class MockPaymentService {

    private static final List<String> ALLOWED_PROFILES = Arrays.asList("dev", "demo");

    private final MockPaymentProperties properties;
    private final Environment environment;
    private final OrderRepo orderRepo;
    private final OrderService orderService;
    private final GroupBuyTradeService groupBuyTradeService;
    private final AppOrderService appOrderService;
    private final MallAppContextService mallAppContextService;

    public boolean isAvailable() {
        if (!properties.isEnabled()) {
            return false;
        }
        List<String> profiles = Arrays.asList(environment.getActiveProfiles());
        // 仅接受dev/demo profile组合；生产或任何未知profile存在时一律拒绝。
        return !profiles.isEmpty() && profiles.stream().allMatch(ALLOWED_PROFILES::contains);
    }

    @Transactional(rollbackFor = Exception.class)
    public MockPayVo pay(Long memberId, Long orderId) {
        this.requireAvailable();
        OrderEntity order = orderRepo.findOneByIdForUpdate(orderId);
        if (order == null || !memberId.equals(order.getMemberId())) {
            throw new BaseException("无该订单权限");
        }
        mallAppContextService.checkShopScope(order.getShopId());
        if (!PaymentMethodEnum.MOCK.getValue().equals(order.getPaymentMethod())) {
            throw new BaseException("该订单未选择模拟支付");
        }
        OrderTypeEnum orderType = OrderTypeEnum.of(String.valueOf(order.getOrderType()));
        if (orderType == null) {
            throw new BaseException("订单类型不支持模拟支付");
        }
        if (OrderStatusEnum.WAIT_PAY.getValue().equals(order.getStatus())) {
            if (order.getPayExpireTime() != null && !LocalDateTime.now().isBefore(order.getPayExpireTime())) {
                throw new BaseException("订单已超过支付时间");
            }
            BigDecimal expectedPayAmount = BigDecimal.valueOf(WxPayService.TEST_PAYMENT_AMOUNT_FEN, 2);
            if (order.getPayAmount() == null
                    || order.getPayAmount().compareTo(expectedPayAmount) != 0) {
                throw new BaseException("订单实付金额不是模拟金额");
            }

            // 复用完整支付成功入口：金额校验、WAIT_PAY条件更新、支付时间和销量均保持一致。
            // CAS失败/已支付由原入口幂等返回，不重复扣库存或触发其他补偿。
            boolean handled = orderService.handlePaySuccess(order.getOrderNo(),
                    "MOCK" + order.getOrderNo(), WxPayService.TEST_PAYMENT_AMOUNT_FEN, "CNY", LocalDateTime.now());
            if (!handled) {
                throw new BaseException("模拟支付处理失败，请刷新后重试");
            }
        } else if (order.getPaySuccessTime() == null) {
            throw new BaseException("仅待付款订单支持模拟支付");
        }
        OrderEntity latest = orderRepo.findOneById(orderId);
        if (latest == null || latest.getPaySuccessTime() == null) {
            throw new BaseException("模拟支付未完成，请刷新后重试");
        }
        if (orderType == OrderTypeEnum.GROUP_BUY
                && OrderStatusEnum.WAIT_GROUP.getValue().equals(latest.getStatus())) {
            groupBuyTradeService.handleOrderPaid(latest.getId());
            latest = orderRepo.findOneById(orderId);
            if (latest == null) {
                throw new BaseException("订单不存在");
            }
        } else if (orderType == OrderTypeEnum.SECKILL) {
            appOrderService.markSeckillPaySuccess(latest);
        }
        MockPayVo vo = new MockPayVo();
        vo.setMockPayment(true);
        vo.setOrderId(orderId);
        vo.setPaySuccess(latest.getPaySuccessTime() != null);
        vo.setPayAmount(latest.getPayAmount());
        return vo;
    }

    public MockPayVo config() {
        MockPayVo vo = new MockPayVo();
        vo.setMockPayment(this.isAvailable());
        return vo;
    }

    private void requireAvailable() {
        if (!this.isAvailable()) {
            throw new BaseException("当前环境未启用模拟支付");
        }
    }
}
