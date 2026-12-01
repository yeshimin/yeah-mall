-- 会员等级、成长值、会员价与生日券增量。
-- 可重复执行；执行后重启后端并重新登录后台。

CREATE TABLE IF NOT EXISTS s_member_level (
    id BIGINT NOT NULL COMMENT '主键ID',
    delete_time DATETIME NOT NULL DEFAULT '9999-12-31 23:59:59' COMMENT '删除时间',
    deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '创建者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    update_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '更新者',
    name VARCHAR(32) NOT NULL COMMENT '等级名称',
    min_growth BIGINT NOT NULL DEFAULT 0 COMMENT '最低成长值',
    is_enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
    sort INT NOT NULL DEFAULT 0 COMMENT '排序',
    remark VARCHAR(255) NOT NULL DEFAULT '' COMMENT '备注',
    PRIMARY KEY (id),
    KEY idx_enabled_growth (is_enabled, min_growth)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员等级';

CREATE TABLE IF NOT EXISTS s_member_growth_ledger (
    id BIGINT NOT NULL COMMENT '主键ID',
    delete_time DATETIME NOT NULL DEFAULT '9999-12-31 23:59:59' COMMENT '删除时间',
    deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '创建者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    update_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '更新者',
    member_id BIGINT NOT NULL COMMENT '会员ID',
    change_growth BIGINT NOT NULL COMMENT '成长值变动值',
    balance_before BIGINT NOT NULL COMMENT '变动前成长值',
    balance_after BIGINT NOT NULL COMMENT '变动后成长值',
    biz_type VARCHAR(32) NOT NULL COMMENT '业务类型',
    biz_id BIGINT NOT NULL COMMENT '业务ID',
    biz_no VARCHAR(64) NOT NULL DEFAULT '' COMMENT '业务单号',
    description VARCHAR(255) NOT NULL DEFAULT '' COMMENT '流水说明',
    PRIMARY KEY (id),
    UNIQUE KEY uk_biz_type_id (biz_type, biz_id),
    KEY idx_member_create (member_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会员成长值流水';

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_member ADD COLUMN growth_value BIGINT NOT NULL DEFAULT 0 COMMENT ''成长值'' AFTER birthday',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_member' AND column_name = 'growth_value');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_member ADD COLUMN level_id BIGINT NULL COMMENT ''会员等级ID'' AFTER growth_value',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_member' AND column_name = 'level_id');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_member ADD INDEX idx_level_id (level_id)',
    'SELECT 1') FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 's_member' AND index_name = 'idx_level_id');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_product_sku ADD COLUMN member_price DECIMAL(12,2) NULL COMMENT ''会员价'' AFTER price',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_product_sku' AND column_name = 'member_price');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_order_item ADD COLUMN original_unit_price DECIMAL(12,2) NULL COMMENT ''商品原价快照'' AFTER unit_price',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_order_item' AND column_name = 'original_unit_price');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_order_item ADD COLUMN member_discount_amount DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT ''会员价优惠金额'' AFTER original_unit_price',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_order_item' AND column_name = 'member_discount_amount');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_mch_coupon ADD COLUMN is_birthday_coupon TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''是否生日券'' AFTER is_points_exchange_enabled',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_mch_coupon' AND column_name = 'is_birthday_coupon');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_mch_coupon ADD COLUMN birthday_valid_days INT NULL COMMENT ''生日券有效天数'' AFTER is_birthday_coupon',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_mch_coupon' AND column_name = 'birthday_valid_days');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_member_coupon ADD COLUMN birthday_grant_year INT NULL COMMENT ''生日券发放年份'' AFTER source_points_order_id',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_member_coupon' AND column_name = 'birthday_grant_year');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_member_coupon ADD UNIQUE KEY uk_member_coupon_birthday (member_id, coupon_id, birthday_grant_year)',
    'SELECT 1') FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 's_member_coupon' AND index_name = 'uk_member_coupon_birthday');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

INSERT INTO s_member_level
    (id, name, min_growth, is_enabled, sort, remark)
SELECT 2126280000000001001, '普通会员', 0, 1, 1, '默认等级'
WHERE NOT EXISTS (SELECT 1 FROM s_member_level WHERE deleted = 0 AND name = '普通会员');
INSERT INTO s_member_level
    (id, name, min_growth, is_enabled, sort, remark)
SELECT 2126280000000001002, '银卡会员', 100, 1, 2, '成长值达到100'
WHERE NOT EXISTS (SELECT 1 FROM s_member_level WHERE deleted = 0 AND name = '银卡会员');
INSERT INTO s_member_level
    (id, name, min_growth, is_enabled, sort, remark)
SELECT 2126280000000001003, '金卡会员', 500, 1, 3, '成长值达到500'
WHERE NOT EXISTS (SELECT 1 FROM s_member_level WHERE deleted = 0 AND name = '金卡会员');
INSERT INTO s_member_level
    (id, name, min_growth, is_enabled, sort, remark)
SELECT 2126280000000001004, '钻石会员', 1000, 1, 4, '成长值达到1000'
WHERE NOT EXISTS (SELECT 1 FROM s_member_level WHERE deleted = 0 AND name = '钻石会员');

UPDATE s_member member
JOIN s_member_level level ON level.deleted = 0 AND level.is_enabled = 1
SET member.level_id = level.id
WHERE member.deleted = 0
  AND member.level_id IS NULL
  AND level.min_growth = (SELECT MIN(l2.min_growth) FROM s_member_level l2 WHERE l2.deleted = 0 AND l2.is_enabled = 1);

UPDATE s_order_item
SET original_unit_price = unit_price
WHERE deleted = 0 AND original_unit_price IS NULL;
