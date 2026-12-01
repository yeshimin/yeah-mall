-- 统一库存流水增量（MySQL 8）：请人工确认后执行，程序不会自动执行。
--
-- 【执行前必须备份】
-- 1. 停止所有 yeah-app / yeah-merchant / yeah-admin / 定时任务实例，避免迁移期间继续写入订单。
-- 2. 使用经批准的数据库备份流程备份 s_product_sku、s_order、s_order_item。
--    本脚本不读取、打印或上传任何连接信息，也不自动执行备份命令。
-- 3. 先在预发布库验证回填结果，再安排业务低峰执行；DDL 会隐式提交，不能依赖外层事务回滚。
--
-- 【迁移口径】
-- 旧版普通订单提交时已扣减 stock，因此历史待付款/待发货订单只补 locked_stock；
-- 未发货且退款未成功的退款中/售后中订单也仍占用库存，需要一并回填。
-- 不再次扣减 stock。迁移后：账面 physical = stock + locked_stock。
-- 秒杀、拼团、积分使用独立池，不参与本次 locked_stock 回填。
--
-- 【幂等】
-- 列/表/索引均按 information_schema 判断后创建。回填仅在流水表为空且 locked_stock 合计为0时执行，
-- 且写入“待付款/待发货普通订单合计值”而非累加值；中断后重跑不会重复累加。
-- s_inventory_ledger 是只追加审计表：业务代码不提供修改/删除入口，运维也不得手工改写历史流水。

-- 1. 普通SKU增加锁定库存。
SET @inventory_locked_column_exists := (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 's_product_sku'
      AND column_name = 'locked_stock'
);
SET @inventory_locked_column_ddl := IF(
    @inventory_locked_column_exists = 0,
    'ALTER TABLE s_product_sku ADD COLUMN locked_stock INT NOT NULL DEFAULT 0 COMMENT ''账面库存=可售库存stock+锁定库存locked_stock'' AFTER stock',
    'SELECT 1'
);
PREPARE inventory_locked_column_stmt FROM @inventory_locked_column_ddl;
EXECUTE inventory_locked_column_stmt;
DEALLOCATE PREPARE inventory_locked_column_stmt;

-- 2. 只追加库存流水。
CREATE TABLE IF NOT EXISTS s_inventory_ledger (
    id BIGINT NOT NULL COMMENT '主键ID',
    pool_type VARCHAR(16) NOT NULL COMMENT '库存池：SOURCE/SECKILL/GROUP_BUY/POINTS',
    pool_sku_id BIGINT NULL COMMENT '独立库存池SKU ID；源池为空',
    shop_id BIGINT NULL COMMENT '店铺ID；积分独立池可为空',
    spu_id BIGINT NULL COMMENT 'SPU ID',
    sku_id BIGINT NULL COMMENT '原始SKU ID；积分独立池可为空',
    biz_type VARCHAR(32) NOT NULL COMMENT '业务类型',
    biz_no VARCHAR(128) NOT NULL DEFAULT '' COMMENT '业务单号',
    idempotent_key VARCHAR(128) NOT NULL COMMENT '全局幂等键',
    physical_before INT NOT NULL COMMENT '变更前账面库存',
    physical_after INT NOT NULL COMMENT '变更后账面库存',
    delta INT NOT NULL COMMENT '账面库存变化',
    available_before INT NOT NULL COMMENT '变更前可售库存',
    available_after INT NOT NULL COMMENT '变更后可售库存',
    available_delta INT NOT NULL COMMENT '可售库存变化',
    locked_before INT NOT NULL COMMENT '变更前锁定库存',
    locked_after INT NOT NULL COMMENT '变更后锁定库存',
    locked_delta INT NOT NULL COMMENT '锁定库存变化',
    operator_type VARCHAR(16) NOT NULL DEFAULT 'SYSTEM' COMMENT '操作人类型',
    operator_id BIGINT NULL COMMENT '操作人ID',
    operator_name VARCHAR(64) NOT NULL DEFAULT '' COMMENT '操作人名称',
    remark VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_inventory_idempotent_key (idempotent_key),
    KEY idx_inventory_pool_sku (pool_type, pool_sku_id, create_time),
    KEY idx_inventory_shop_time (shop_id, create_time),
    KEY idx_inventory_sku_time (sku_id, create_time),
    KEY idx_inventory_biz (biz_type, biz_no),
    KEY idx_inventory_shop_biz_time (shop_id, biz_type, create_time)
) ENGINE=InnoDB COMMENT='库存只追加流水';

-- 兼容表已存在但索引不完整的重复执行场景。
SET @inventory_idempotent_index_exists := (
    SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 's_inventory_ledger'
      AND index_name = 'uk_inventory_idempotent_key'
);
SET @inventory_idempotent_index_ddl := IF(
    @inventory_idempotent_index_exists = 0,
    'ALTER TABLE s_inventory_ledger ADD UNIQUE KEY uk_inventory_idempotent_key (idempotent_key)',
    'SELECT 1'
);
PREPARE inventory_idempotent_index_stmt FROM @inventory_idempotent_index_ddl;
EXECUTE inventory_idempotent_index_stmt;
DEALLOCATE PREPARE inventory_idempotent_index_stmt;

SET @inventory_pool_index_exists := (
    SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 's_inventory_ledger'
      AND index_name = 'idx_inventory_pool_sku'
);
SET @inventory_pool_index_ddl := IF(
    @inventory_pool_index_exists = 0,
    'ALTER TABLE s_inventory_ledger ADD KEY idx_inventory_pool_sku (pool_type, pool_sku_id, create_time)',
    'SELECT 1'
);
PREPARE inventory_pool_index_stmt FROM @inventory_pool_index_ddl;
EXECUTE inventory_pool_index_stmt;
DEALLOCATE PREPARE inventory_pool_index_stmt;

SET @inventory_shop_index_exists := (
    SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 's_inventory_ledger'
      AND index_name = 'idx_inventory_shop_time'
);
SET @inventory_shop_index_ddl := IF(
    @inventory_shop_index_exists = 0,
    'ALTER TABLE s_inventory_ledger ADD KEY idx_inventory_shop_time (shop_id, create_time)',
    'SELECT 1'
);
PREPARE inventory_shop_index_stmt FROM @inventory_shop_index_ddl;
EXECUTE inventory_shop_index_stmt;
DEALLOCATE PREPARE inventory_shop_index_stmt;

SET @inventory_sku_index_exists := (
    SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 's_inventory_ledger'
      AND index_name = 'idx_inventory_sku_time'
);
SET @inventory_sku_index_ddl := IF(
    @inventory_sku_index_exists = 0,
    'ALTER TABLE s_inventory_ledger ADD KEY idx_inventory_sku_time (sku_id, create_time)',
    'SELECT 1'
);
PREPARE inventory_sku_index_stmt FROM @inventory_sku_index_ddl;
EXECUTE inventory_sku_index_stmt;
DEALLOCATE PREPARE inventory_sku_index_stmt;

SET @inventory_biz_index_exists := (
    SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 's_inventory_ledger'
      AND index_name = 'idx_inventory_biz'
);
SET @inventory_biz_index_ddl := IF(
    @inventory_biz_index_exists = 0,
    'ALTER TABLE s_inventory_ledger ADD KEY idx_inventory_biz (biz_type, biz_no)',
    'SELECT 1'
);
PREPARE inventory_biz_index_stmt FROM @inventory_biz_index_ddl;
EXECUTE inventory_biz_index_stmt;
DEALLOCATE PREPARE inventory_biz_index_stmt;

SET @inventory_shop_biz_index_exists := (
    SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 's_inventory_ledger'
      AND index_name = 'idx_inventory_shop_biz_time'
);
SET @inventory_shop_biz_index_ddl := IF(
    @inventory_shop_biz_index_exists = 0,
    'ALTER TABLE s_inventory_ledger ADD KEY idx_inventory_shop_biz_time (shop_id, biz_type, create_time)',
    'SELECT 1'
);
PREPARE inventory_shop_biz_index_stmt FROM @inventory_shop_biz_index_ddl;
EXECUTE inventory_shop_biz_index_stmt;
DEALLOCATE PREPARE inventory_shop_biz_index_stmt;

-- 3. 店铺库存预警配置。未配置时服务端默认阈值为10。
CREATE TABLE IF NOT EXISTS s_inventory_config (
    shop_id BIGINT NOT NULL COMMENT '店铺ID',
    warning_threshold INT NOT NULL DEFAULT 10 COMMENT '可售库存预警阈值',
    PRIMARY KEY (shop_id)
) ENGINE=InnoDB COMMENT='店铺库存预警配置';

-- 4. 历史普通订单锁定库存回填。
-- 只在首次迁移（无任何流水且所有locked_stock仍为0）执行；使用覆盖值保证中断重跑幂等。
SET @inventory_ledger_count := (SELECT COUNT(*) FROM s_inventory_ledger);
SET @inventory_locked_total := (SELECT COALESCE(SUM(locked_stock), 0) FROM s_product_sku);
SET @inventory_pending_count := (
    SELECT COUNT(*)
    FROM s_order o
    INNER JOIN s_order_item oi ON oi.order_id = o.id AND oi.deleted = 0
    WHERE o.deleted = 0
      AND o.order_type = '1'
      AND (o.status IN ('1', '2')
           OR (o.status IN ('6', '7') AND o.ship_time IS NULL AND COALESCE(o.refund_status, '0') <> '3'))
);

SET @inventory_backfill_sql := IF(
    @inventory_ledger_count = 0 AND @inventory_locked_total = 0 AND @inventory_pending_count > 0,
    'UPDATE s_product_sku sku
     LEFT JOIN (
         SELECT oi.sku_id, SUM(oi.quantity) AS locked_quantity
         FROM s_order o
         INNER JOIN s_order_item oi ON oi.order_id = o.id AND oi.deleted = 0
         WHERE o.deleted = 0
           AND o.order_type = ''1''
           AND (o.status IN (''1'', ''2'')
               OR (o.status IN (''6'', ''7'') AND o.ship_time IS NULL AND COALESCE(o.refund_status, ''0'') <> ''3''))
         GROUP BY oi.sku_id
     ) pending ON pending.sku_id = sku.id
     SET sku.locked_stock = COALESCE(pending.locked_quantity, 0)
     WHERE sku.deleted = 0',
    'SELECT 1'
);
PREPARE inventory_backfill_stmt FROM @inventory_backfill_sql;
EXECUTE inventory_backfill_stmt;
DEALLOCATE PREPARE inventory_backfill_stmt;

-- 5. 部署后核对（只读）：
-- SELECT COUNT(*) AS negative_sku FROM s_product_sku WHERE stock < 0 OR locked_stock < 0;
-- SELECT sku.id, sku.stock, sku.locked_stock, pending.locked_quantity
-- FROM s_product_sku sku
-- LEFT JOIN (
--     SELECT oi.sku_id, SUM(oi.quantity) AS locked_quantity
--     FROM s_order o JOIN s_order_item oi ON oi.order_id = o.id AND oi.deleted = 0
--     WHERE o.deleted = 0 AND o.order_type = '1'
--       AND (o.status IN ('1', '2')
--            OR (o.status IN ('6', '7') AND o.ship_time IS NULL AND COALESCE(o.refund_status, '0') <> '3'))
--     GROUP BY oi.sku_id
-- ) pending ON pending.sku_id = sku.id
-- WHERE sku.deleted = 0 AND sku.locked_stock <> COALESCE(pending.locked_quantity, 0);
-- 核对无误后再启动新版本服务。不要通过 UPDATE/DELETE 修正 s_inventory_ledger。
