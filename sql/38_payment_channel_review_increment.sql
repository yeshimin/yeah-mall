-- 拆单模式支付配置：商家级配置、店铺覆盖、平台审核。
-- 可重复执行；执行后重启后端。

START TRANSACTION;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_payment_channel ADD COLUMN merchant_id BIGINT NULL COMMENT ''内部商家ID'' AFTER shop_id',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_payment_channel' AND column_name = 'merchant_id');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_payment_channel ADD COLUMN route_level VARCHAR(16) NOT NULL DEFAULT ''PLATFORM'' COMMENT ''PLATFORM/MERCHANT/SHOP'' AFTER merchant_id',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_payment_channel' AND column_name = 'route_level');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_payment_channel ADD COLUMN review_status VARCHAR(16) NOT NULL DEFAULT ''APPROVED'' COMMENT ''DRAFT/PENDING/APPROVED/REJECTED'' AFTER is_enabled',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_payment_channel' AND column_name = 'review_status');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_payment_channel ADD COLUMN review_remark VARCHAR(255) NOT NULL DEFAULT '''' COMMENT ''审核备注'' AFTER review_status',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_payment_channel' AND column_name = 'review_remark');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_payment_channel ADD COLUMN review_by BIGINT NULL COMMENT ''审核人ID'' AFTER review_remark',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_payment_channel' AND column_name = 'review_by');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_payment_channel ADD COLUMN review_time DATETIME NULL COMMENT ''审核时间'' AFTER review_by',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_payment_channel' AND column_name = 'review_time');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 兼容存量数据：平台通道为 PLATFORM，店铺通道为 SHOP；存量配置视为已审核。
UPDATE s_payment_channel
SET route_level = 'PLATFORM'
WHERE deleted = 0 AND shop_id = 0;

UPDATE s_payment_channel pc
JOIN s_shop s ON s.id = pc.shop_id
SET pc.route_level = 'SHOP', pc.merchant_id = s.mch_id
WHERE pc.deleted = 0 AND pc.shop_id > 0;

COMMIT;