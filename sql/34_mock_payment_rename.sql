-- 将模拟支付的旧命名统一为 MOCK/mock，可重复执行。
-- 执行后再部署使用 PaymentMethodEnum.MOCK 的后端版本。

UPDATE s_order
SET payment_method = 'MOCK',
    payment_trade_type = 'MOCK'
WHERE payment_method = 'DEMO'
   OR payment_trade_type = 'DEMO';

ALTER TABLE s_order
    MODIFY COLUMN payment_method VARCHAR(16) NOT NULL DEFAULT 'JSAPI'
        COMMENT '订单支付方式：JSAPI/WX_H5/MOCK';
