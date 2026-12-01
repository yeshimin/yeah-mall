-- 店铺分销基础功能：请人工确认后执行，程序不会自动执行。
-- 口径：分销归商家运营，平台只读总览；佣金按订单明细逐商品计算，商家出资、线下打款。
-- 执行后请退出并重新登录刷新平台/商家动态菜单。

START TRANSACTION;

CREATE TABLE IF NOT EXISTS s_mch_distribution_config (
    id BIGINT NOT NULL COMMENT '主键ID',
    delete_time DATETIME NOT NULL DEFAULT '9999-12-31 23:59:59' COMMENT '删除时间',
    deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '创建者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    update_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '更新者',
    mch_id BIGINT NOT NULL COMMENT '商家ID',
    shop_id BIGINT NOT NULL COMMENT '店铺ID',
    is_enabled TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否启用分销',
    level_count TINYINT NOT NULL DEFAULT 1 COMMENT '分销层级：1一级，2二级',
    level1_rate DECIMAL(5,2) NOT NULL DEFAULT 0 COMMENT '一级佣金比例，百分比',
    level2_rate DECIMAL(5,2) NOT NULL DEFAULT 0 COMMENT '二级佣金比例，百分比',
    product_scope TINYINT NOT NULL DEFAULT 1 COMMENT '商品范围：1全部商品，2指定商品',
    freeze_days INT NOT NULL DEFAULT 7 COMMENT '订单完成后冻结天数',
    min_payout_amount DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '最低打款金额',
    apply_audit TINYINT(1) NOT NULL DEFAULT 1 COMMENT '推广员申请是否需要审核',
    remark VARCHAR(255) NOT NULL DEFAULT '' COMMENT '备注',
    PRIMARY KEY (id),
    UNIQUE KEY uk_shop_id (shop_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='店铺分销配置';

CREATE TABLE IF NOT EXISTS s_mch_distribution_promoter (
    id BIGINT NOT NULL COMMENT '主键ID',
    delete_time DATETIME NOT NULL DEFAULT '9999-12-31 23:59:59' COMMENT '删除时间',
    deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '创建者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    update_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '更新者',
    mch_id BIGINT NOT NULL COMMENT '商家ID',
    shop_id BIGINT NOT NULL COMMENT '店铺ID',
    member_id BIGINT NOT NULL COMMENT '会员ID',
    invite_code VARCHAR(16) NOT NULL COMMENT '全局唯一邀请码',
    status VARCHAR(2) NOT NULL DEFAULT '1' COMMENT '状态：1待审核，2已通过，3已拒绝，4已停用',
    apply_remark VARCHAR(255) NOT NULL DEFAULT '' COMMENT '申请备注',
    audit_remark VARCHAR(255) NOT NULL DEFAULT '' COMMENT '审核备注',
    audit_time DATETIME DEFAULT NULL COMMENT '审核时间',
    audit_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '审核人',
    PRIMARY KEY (id),
    UNIQUE KEY uk_shop_member (shop_id, member_id),
    UNIQUE KEY uk_invite_code (invite_code),
    KEY idx_shop_status (shop_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='店铺分销推广员';

CREATE TABLE IF NOT EXISTS s_mch_distribution_relation (
    id BIGINT NOT NULL COMMENT '主键ID',
    delete_time DATETIME NOT NULL DEFAULT '9999-12-31 23:59:59' COMMENT '删除时间',
    deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '创建者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    update_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '更新者',
    mch_id BIGINT NOT NULL COMMENT '商家ID',
    shop_id BIGINT NOT NULL COMMENT '店铺ID',
    promoter_member_id BIGINT NOT NULL COMMENT '直接邀请人会员ID',
    invitee_member_id BIGINT NOT NULL COMMENT '被邀请人会员ID',
    bind_source VARCHAR(16) NOT NULL DEFAULT 'register' COMMENT '绑定来源：register注册，login登录',
    bind_time DATETIME NOT NULL COMMENT '绑定时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_shop_invitee (shop_id, invitee_member_id),
    KEY idx_shop_promoter (shop_id, promoter_member_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='店铺分销邀请关系';

CREATE TABLE IF NOT EXISTS s_mch_distribution_event (
    id BIGINT NOT NULL COMMENT '主键ID',
    delete_time DATETIME NOT NULL DEFAULT '9999-12-31 23:59:59' COMMENT '删除时间',
    deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '创建者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    update_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '更新者',
    mch_id BIGINT NOT NULL COMMENT '商家ID',
    shop_id BIGINT NOT NULL COMMENT '店铺ID',
    promoter_member_id BIGINT NOT NULL COMMENT '推广员会员ID',
    invitee_member_id BIGINT DEFAULT NULL COMMENT '被邀请人会员ID',
    event_type VARCHAR(24) NOT NULL COMMENT '事件类型：visit/register/login/order/complete/refund',
    order_id BIGINT DEFAULT NULL COMMENT '订单ID',
    order_no VARCHAR(32) NOT NULL DEFAULT '' COMMENT '订单编号',
    amount DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '订单金额',
    event_time DATETIME NOT NULL COMMENT '事件时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_shop_promoter_type_order (shop_id, promoter_member_id, event_type, order_id),
    KEY idx_shop_promoter_time (shop_id, promoter_member_id, event_time),
    KEY idx_invitee_time (invitee_member_id, event_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='店铺分销漏斗事件';

CREATE TABLE IF NOT EXISTS s_mch_distribution_product_rate (
    id BIGINT NOT NULL COMMENT '主键ID',
    delete_time DATETIME NOT NULL DEFAULT '9999-12-31 23:59:59' COMMENT '删除时间',
    deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '创建者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    update_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '更新者',
    mch_id BIGINT NOT NULL COMMENT '商家ID',
    shop_id BIGINT NOT NULL COMMENT '店铺ID',
    spu_id BIGINT NOT NULL COMMENT '商品SPU ID',
    level1_rate DECIMAL(5,2) DEFAULT NULL COMMENT '一级佣金比例，空表示继承店铺默认',
    level2_rate DECIMAL(5,2) DEFAULT NULL COMMENT '二级佣金比例，空表示继承店铺默认',
    is_enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否参与分销',
    PRIMARY KEY (id),
    UNIQUE KEY uk_shop_spu (shop_id, spu_id),
    KEY idx_shop_enabled (shop_id, is_enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='店铺分销商品费率覆盖';

CREATE TABLE IF NOT EXISTS s_mch_distribution_commission (
    id BIGINT NOT NULL COMMENT '主键ID',
    delete_time DATETIME NOT NULL DEFAULT '9999-12-31 23:59:59' COMMENT '删除时间',
    deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '创建者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    update_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '更新者',
    mch_id BIGINT NOT NULL COMMENT '商家ID',
    shop_id BIGINT NOT NULL COMMENT '店铺ID',
    order_id BIGINT NOT NULL COMMENT '订单ID',
    order_item_id BIGINT NOT NULL COMMENT '订单明细ID',
    order_no VARCHAR(32) NOT NULL COMMENT '订单编号',
    spu_id BIGINT NOT NULL COMMENT '商品SPU ID（秒杀/拼团为原始商品SPU）',
    sku_id BIGINT NOT NULL COMMENT '订单明细SKU ID',
    spu_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT '商品名称快照',
    sku_name VARCHAR(128) NOT NULL DEFAULT '' COMMENT 'SKU名称快照',
    spu_main_image VARCHAR(255) NOT NULL DEFAULT '' COMMENT '商品主图快照',
    promoter_member_id BIGINT NOT NULL COMMENT '推广员会员ID',
    invitee_member_id BIGINT NOT NULL COMMENT '被邀请人会员ID',
    level TINYINT NOT NULL COMMENT '分销层级：1一级，2二级',
    commission_type TINYINT NOT NULL DEFAULT 1 COMMENT '佣金类型：1正常佣金，2退款追回',
    base_amount DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '佣金计算基数',
    rate DECIMAL(5,2) NOT NULL DEFAULT 0 COMMENT '佣金比例，百分比',
    amount DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '佣金金额，追回为负数',
    status VARCHAR(2) NOT NULL DEFAULT '1' COMMENT '状态：1待订单完成，2待结算，3打款中，4已打款，5已取消',
    available_time DATETIME DEFAULT NULL COMMENT '可结算时间',
    payout_id BIGINT DEFAULT NULL COMMENT '打款批次ID',
    settled_time DATETIME DEFAULT NULL COMMENT '打款时间',
    freeze_days INT NOT NULL DEFAULT 0 COMMENT '订单完成后的冻结天数快照',
    remark VARCHAR(255) NOT NULL DEFAULT '' COMMENT '备注',
    PRIMARY KEY (id),
    UNIQUE KEY uk_item_promoter_level_type (order_item_id, promoter_member_id, level, commission_type),
    KEY idx_shop_status_time (shop_id, status, available_time),
    KEY idx_promoter_status (promoter_member_id, status),
    KEY idx_order_id (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='店铺分销佣金台账';

CREATE TABLE IF NOT EXISTS s_mch_distribution_payout (
    id BIGINT NOT NULL COMMENT '主键ID',
    delete_time DATETIME NOT NULL DEFAULT '9999-12-31 23:59:59' COMMENT '删除时间',
    deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '创建者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    update_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '更新者',
    mch_id BIGINT NOT NULL COMMENT '商家ID',
    shop_id BIGINT NOT NULL COMMENT '店铺ID',
    promoter_member_id BIGINT NOT NULL COMMENT '推广员会员ID',
    payout_no VARCHAR(32) NOT NULL COMMENT '打款批次编号',
    amount DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '打款金额',
    commission_count INT NOT NULL DEFAULT 0 COMMENT '佣金记录数',
    status VARCHAR(2) NOT NULL DEFAULT '1' COMMENT '状态：1待打款，2已打款，3已取消',
    pay_method VARCHAR(16) NOT NULL DEFAULT 'offline' COMMENT '打款方式',
    transaction_no VARCHAR(64) NOT NULL DEFAULT '' COMMENT '线下转账流水号',
    proof VARCHAR(255) NOT NULL DEFAULT '' COMMENT '打款凭证文件Key',
    paid_time DATETIME DEFAULT NULL COMMENT '打款时间',
    remark VARCHAR(255) NOT NULL DEFAULT '' COMMENT '备注',
    PRIMARY KEY (id),
    UNIQUE KEY uk_payout_no (payout_no),
    KEY idx_shop_status_time (shop_id, status, create_time),
    KEY idx_promoter_time (promoter_member_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='店铺分销打款批次';

-- ----------------------------------------------------------------------------
-- 平台菜单：仅分销总览（只读）
-- ----------------------------------------------------------------------------
SET @dist_seed_id := CAST(
    (UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000 - 1288834974657) * 4194304 + 4000 AS UNSIGNED
);

SET @mall_parent_id := (
    SELECT parent_id FROM sys_res
    WHERE deleted = 0 AND component = 'mall/member/index' LIMIT 1
);

SET @dist_overview_res_id := (
    SELECT id FROM sys_res
    WHERE deleted = 0 AND component = 'mall/distribution/index' LIMIT 1
);

INSERT INTO sys_res
    (id, type, parent_id, group_id, name, permission, path, component, icon,
     is_link, link_url, status, visible, sort, remark)
SELECT @dist_seed_id + 1, 2, COALESCE(@mall_parent_id, 27), 0,
       '分销总览', 'admin:distribution:query', 'distribution', 'mall/distribution/index', 'Share',
       0, '', '1', 1, 12, '平台只读查看各店铺分销规模与佣金统计'
WHERE @dist_overview_res_id IS NULL;

SET @dist_overview_res_id := (
    SELECT id FROM sys_res
    WHERE deleted = 0 AND component = 'mall/distribution/index' LIMIT 1
);

INSERT INTO sys_role_res (id, role_id, res_id, mount_id)
SELECT @dist_seed_id + 2, 1, @dist_overview_res_id, 0
WHERE NOT EXISTS (
    SELECT 1 FROM sys_role_res
    WHERE deleted = 0 AND role_id = 1 AND res_id = @dist_overview_res_id AND mount_id = 0
);

-- ----------------------------------------------------------------------------
-- 商家菜单：分销管理分组 + 5 个页面
-- ----------------------------------------------------------------------------
SET @mall_root := (
    SELECT id FROM mch_res WHERE deleted = 0 AND component = 'Layout' AND path = '/mall' LIMIT 1
);

SET @dist_group_id := (
    SELECT id FROM mch_res WHERE deleted = 0 AND component = 'Layout' AND path = '/mall/distribution' LIMIT 1
);

INSERT INTO mch_res
    (type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT 1, 0, '分销管理', '', '/mall/distribution', 'Layout', 'Connection',
       0, '', '1', 1, 11, '店铺分销：设置、推广员、商品费率、佣金与打款'
WHERE @dist_group_id IS NULL;

SET @dist_group_id := (
    SELECT id FROM mch_res WHERE deleted = 0 AND component = 'Layout' AND path = '/mall/distribution' LIMIT 1
);

INSERT INTO mch_res
    (type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT 2, @dist_group_id, '分销设置', '', '/mall/distribution/settings',
       'mall/mch-distribution/settings/index', 'Setting', 0, '', '1', 1, 1, '店铺分销开关、层级、默认费率与冻结天数'
WHERE NOT EXISTS (
    SELECT 1 FROM mch_res WHERE deleted = 0 AND component = 'mall/mch-distribution/settings/index'
);

INSERT INTO mch_res
    (type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT 2, @dist_group_id, '推广员管理', '', '/mall/distribution/promoters',
       'mall/mch-distribution/promoters/index', 'User', 0, '', '1', 1, 2, '推广员申请审核、邀请码与团队'
WHERE NOT EXISTS (
    SELECT 1 FROM mch_res WHERE deleted = 0 AND component = 'mall/mch-distribution/promoters/index'
);

INSERT INTO mch_res
    (type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT 2, @dist_group_id, '商品费率', '', '/mall/distribution/product-rates',
       'mall/mch-distribution/product-rates/index', 'Goods', 0, '', '1', 1, 3, '按商品覆盖分销费率或停用分销'
WHERE NOT EXISTS (
    SELECT 1 FROM mch_res WHERE deleted = 0 AND component = 'mall/mch-distribution/product-rates/index'
);

INSERT INTO mch_res
    (type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT 2, @dist_group_id, '佣金记录', '', '/mall/distribution/commissions',
       'mall/mch-distribution/commissions/index', 'Money', 0, '', '1', 1, 4, '按订单明细查看一级/二级佣金与退款追回'
WHERE NOT EXISTS (
    SELECT 1 FROM mch_res WHERE deleted = 0 AND component = 'mall/mch-distribution/commissions/index'
);

INSERT INTO mch_res
    (type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT 2, @dist_group_id, '打款记录', '', '/mall/distribution/payouts',
       'mall/mch-distribution/payouts/index', 'Money', 0, '', '1', 1, 5, '线下打款批次、凭证与状态'
WHERE NOT EXISTS (
    SELECT 1 FROM mch_res WHERE deleted = 0 AND component = 'mall/mch-distribution/payouts/index'
);

COMMIT;
