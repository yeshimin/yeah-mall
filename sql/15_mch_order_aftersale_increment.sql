-- 商家「交易服务-订单管理」售后闭环增量：请人工确认后执行，程序不会自动执行。
-- 适用：已执行过 00 种子及后续任意增量之后，直接执行本脚本即可，幂等可重复。
-- 配套代码：OrderEntity/OrderVo 新增 refundType 与退货物流字段；
--   App applyRefund 支持售后类型、新增 submitReturnLogistics 回填退货物流；
--   商家 confirmRefund 对退货退款延迟到确认收货后触发退款，新增 confirmReturnReceive / queryReturnTracking。
-- 说明：
--   1) 售后类型沿用订单类型写法 tinyint + 默认 1（仅退款），历史订单全部按仅退款兼容。
--   2) 退货物流字符串列沿用 s_order 既有约定 NOT NULL DEFAULT ''，时间列允许 NULL。
--   3) 执行后需重新构建并重启 yeah-app / yeah-merchant（及依赖 yeah-biz-data 的 yeah-admin）。

-- ---------- refund_type ----------
SET @col_exists := (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_order' AND column_name = 'refund_type');
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE s_order ADD COLUMN refund_type tinyint(2) NOT NULL DEFAULT 1 COMMENT ''售后类型：1-仅退款 2-退货退款'' AFTER refund_summary',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- return_delivery_provider_code ----------
SET @col_exists := (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_order' AND column_name = 'return_delivery_provider_code');
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE s_order ADD COLUMN return_delivery_provider_code varchar(32) NOT NULL DEFAULT '''' COMMENT ''退货物流公司编码'' AFTER refund_type',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- return_delivery_provider_name ----------
SET @col_exists := (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_order' AND column_name = 'return_delivery_provider_name');
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE s_order ADD COLUMN return_delivery_provider_name varchar(64) NOT NULL DEFAULT '''' COMMENT ''退货物流公司名称'' AFTER return_delivery_provider_code',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- return_tracking_no ----------
SET @col_exists := (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_order' AND column_name = 'return_tracking_no');
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE s_order ADD COLUMN return_tracking_no varchar(32) NOT NULL DEFAULT '''' COMMENT ''退货物流单号'' AFTER return_delivery_provider_name',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- return_ship_time ----------
SET @col_exists := (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_order' AND column_name = 'return_ship_time');
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE s_order ADD COLUMN return_ship_time datetime DEFAULT NULL COMMENT ''买家退货发货时间'' AFTER return_tracking_no',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- return_receive_time ----------
SET @col_exists := (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_order' AND column_name = 'return_receive_time');
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE s_order ADD COLUMN return_receive_time datetime DEFAULT NULL COMMENT ''商家确认收货时间'' AFTER return_ship_time',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;