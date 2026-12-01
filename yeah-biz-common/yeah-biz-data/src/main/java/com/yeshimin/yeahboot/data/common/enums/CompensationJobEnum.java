package com.yeshimin.yeahboot.data.common.enums;

import com.yeshimin.yeahboot.common.common.enums.base.IValueEnum;
import lombok.Getter;

/**
 * 补偿任务枚举。
 */
@Getter
public enum CompensationJobEnum implements IValueEnum {

    ORDER_AUTO_CANCEL("order.auto-cancel", "订单支付超时自动取消"),
    ORDER_AUTO_RECEIVE("order.auto-receive", "订单签收超时自动确认"),
    DELIVERY_TRACKING_SYNC("delivery.tracking-sync", "物流轨迹同步"),
    SECKILL_QUOTA_CHECK("seckill.quota-check", "秒杀名额与支付超时检查"),
    GROUP_BUY_SETTLEMENT("group-buy.settlement", "拼团活动结算补偿"),
    REFUND_RECONCILE("refund.reconcile", "退款任务补偿"),
    POINTS_ORDER_AUTO_COMPLETE("points-order.auto-complete", "积分订单自动完成"),
    MEMBER_GROWTH_RELEASE("member.growth-release", "会员成长值到期发放"),
    TEST_ALERT("system.test-alert", "补偿告警测试");

    /**
     * 枚举值
     */
    private final String value;

    /**
     * 枚举描述
     */
    private final String desc;

    CompensationJobEnum(String value, String desc) {
        this.value = value;
        this.desc = desc;
    }

    public static CompensationJobEnum of(String value) {
        for (CompensationJobEnum item : values()) {
            if (item.getValue().equals(value)) {
                return item;
            }
        }
        return null;
    }
}
