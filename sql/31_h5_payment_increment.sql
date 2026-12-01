-- H5 支付与订单支付方式快照增量，可重复执行。

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_order ADD COLUMN payment_method VARCHAR(16) NOT NULL DEFAULT ''JSAPI'' COMMENT ''订单支付方式：JSAPI/WX_H5/MOCK'' AFTER app_target',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_order' AND column_name = 'payment_method');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_order ADD COLUMN payment_trade_type VARCHAR(16) NOT NULL DEFAULT ''JSAPI'' COMMENT ''微信交易类型快照'' AFTER payment_method',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_order' AND column_name = 'payment_trade_type');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_order ADD COLUMN wx_h5_url VARCHAR(1024) NOT NULL DEFAULT '''' COMMENT ''微信H5支付链接'' AFTER wx_prepay_id',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_order' AND column_name = 'wx_h5_url');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_order ADD INDEX idx_order_payment_method (payment_method, status)',
    'SELECT 1') FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 's_order' AND index_name = 'idx_order_payment_method');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_payment_channel ADD COLUMN h5_app_id VARCHAR(64) NULL COMMENT ''H5支付AppID，空时使用全局配置'' AFTER app_id',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_payment_channel' AND column_name = 'h5_app_id');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
