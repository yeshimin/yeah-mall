-- 运费模板增量：店铺模板、省份覆盖、SPU 覆盖、订单运费字段与商家菜单。
-- 可重复执行；执行后重启后端并退出重新登录刷新商家菜单。

START TRANSACTION;

CREATE TABLE IF NOT EXISTS s_freight_template (
    id BIGINT NOT NULL COMMENT '主键ID',
    mch_id BIGINT NOT NULL COMMENT '商户ID',
    shop_id BIGINT NOT NULL COMMENT '店铺ID',
    name VARCHAR(64) NOT NULL COMMENT '模板名称',
    default_fee DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '默认运费',
    free_threshold DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '满额免邮门槛，0表示不设门槛',
    is_default TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否店铺默认模板',
    is_enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否启用',
    delete_time DATETIME NULL COMMENT '删除时间',
    deleted INT NOT NULL DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by VARCHAR(64) NOT NULL DEFAULT '' COMMENT '创建者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
    update_by VARCHAR(64) NOT NULL DEFAULT '' COMMENT '更新者',
    PRIMARY KEY (id),
    KEY idx_freight_template_shop (shop_id, is_enabled, is_default),
    KEY idx_freight_template_mch (mch_id)
) ENGINE=InnoDB COMMENT='店铺运费模板';

CREATE TABLE IF NOT EXISTS s_freight_template_region (
    id BIGINT NOT NULL COMMENT '主键ID',
    template_id BIGINT NOT NULL COMMENT '运费模板ID',
    province_code VARCHAR(16) NOT NULL COMMENT '省份编码',
    province_name VARCHAR(32) NOT NULL DEFAULT '' COMMENT '省份名称',
    fee DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT '省份固定运费',
    free_threshold DECIMAL(10,2) NULL COMMENT '省份满额免邮门槛，空时继承模板',
    delete_time DATETIME NULL COMMENT '删除时间',
    deleted INT NOT NULL DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by VARCHAR(64) NOT NULL DEFAULT '' COMMENT '创建者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
    update_by VARCHAR(64) NOT NULL DEFAULT '' COMMENT '更新者',
    PRIMARY KEY (id),
    KEY idx_freight_region_template (template_id, province_code)
) ENGINE=InnoDB COMMENT='运费模板省份覆盖';

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_product_spu ADD COLUMN freight_template_id BIGINT NULL COMMENT ''运费模板ID'' AFTER video_cover_file_key',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_product_spu' AND column_name = 'freight_template_id');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_order ADD COLUMN freight_amount DECIMAL(10,2) NOT NULL DEFAULT 0.00 COMMENT ''运费金额'' AFTER discount_amount',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_order' AND column_name = 'freight_amount');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @mall_root := (
    SELECT id FROM mch_res
    WHERE deleted = 0 AND component = 'Layout' AND path = '/mall'
    LIMIT 1
);
SET @shop_group := (
    SELECT id FROM mch_res
    WHERE deleted = 0 AND component = 'Layout' AND path = '/mall/shop-manage'
    LIMIT 1
);
SET @freight_menu := (
    SELECT id FROM mch_res
    WHERE deleted = 0 AND component = 'mall/freight/index'
    LIMIT 1
);
SET @freight_new_id := (SELECT COALESCE(MAX(id), 0) + 1 FROM mch_res);

INSERT INTO mch_res
    (id, type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT @freight_new_id, 2, COALESCE(@shop_group, @mall_root), '运费模板', '', '/mall/freight',
       'mall/freight/index', 'Van', 0, '', '1', 1, 4, '店铺运费模板与省份覆盖'
WHERE @freight_menu IS NULL;

UPDATE mch_res
SET parent_id = COALESCE(@shop_group, @mall_root), name = '运费模板', path = '/mall/freight',
    component = 'mall/freight/index', icon = 'Van', visible = 1, status = '1', sort = 4, update_time = NOW()
WHERE deleted = 0 AND component = 'mall/freight/index';

COMMIT;