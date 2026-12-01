package com.yeshimin.yeahboot.app.service;

import cn.hutool.core.util.StrUtil;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.common.properties.WxH5PayProperties;
import com.yeshimin.yeahboot.data.common.enums.PaymentMethodEnum;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 解析 App 端显式选择的支付方式。
 */
@Service
@RequiredArgsConstructor
public class AppPaymentMethodService {

    private final MockPaymentService mockPaymentService;
    private final WxH5PayProperties wxH5PayProperties;

    public PaymentMethodEnum resolve(String requested, String paymentClient) {
        String value = StrUtil.trimToEmpty(requested).toUpperCase();
        if (value.isEmpty()) {
            return "h5".equalsIgnoreCase(paymentClient) ? PaymentMethodEnum.WX_H5 : PaymentMethodEnum.JSAPI;
        }
        PaymentMethodEnum method = PaymentMethodEnum.of(value);
        if (method == null) {
            throw new BaseException("支付方式不支持");
        }
        if (PaymentMethodEnum.MOCK == method && !mockPaymentService.isAvailable()) {
            throw new BaseException("当前环境未启用模拟支付");
        }
        if (PaymentMethodEnum.WX_H5 == method) {
            if (!"h5".equalsIgnoreCase(paymentClient)) {
                throw new BaseException("H5支付仅可在H5客户端使用");
            }
            if (!wxH5PayProperties.isEnabled()) {
                throw new BaseException("H5支付尚未启用");
            }
        }
        return method;
    }

    public PaymentMethodEnum resolveForOrder(OrderEntity order, String requested, String paymentClient) {
        PaymentMethodEnum method = this.resolve(requested, paymentClient);
        if (StrUtil.isNotBlank(order.getPaymentMethod())
                && !method.getValue().equals(order.getPaymentMethod())) {
            throw new BaseException("订单支付方式已固定，不能切换");
        }
        return method;
    }

    public String tradeType(PaymentMethodEnum method) {
        if (PaymentMethodEnum.WX_H5 == method) {
            return "H5";
        }
        if (PaymentMethodEnum.MOCK == method) {
            return "MOCK";
        }
        return "JSAPI";
    }
}
