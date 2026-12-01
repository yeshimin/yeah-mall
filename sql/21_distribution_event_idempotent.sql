-- 分销漏斗事件幂等增量：请人工确认后执行，程序不会自动执行。
-- 唯一业务键覆盖订单类事件；visit/register/login 等 order_id 为 NULL 的事件不受影响。

-- 1. 按唯一业务键清理历史重复数据，保留最早写入的一条。
DELETE event
FROM s_mch_distribution_event event
INNER JOIN (
    SELECT shop_id, promoter_member_id, event_type, order_id, MIN(id) AS keep_id
    FROM s_mch_distribution_event
    WHERE order_id IS NOT NULL
    GROUP BY shop_id, promoter_member_id, event_type, order_id
    HAVING COUNT(*) > 1
) duplicate
    ON duplicate.shop_id = event.shop_id
    AND duplicate.promoter_member_id = event.promoter_member_id
    AND duplicate.event_type = event.event_type
    AND duplicate.order_id = event.order_id
WHERE event.id <> duplicate.keep_id;

-- 2. 可重复执行地补充唯一索引。
SET @distribution_event_index_exists := (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 's_mch_distribution_event'
      AND index_name = 'uk_shop_promoter_type_order'
);

SET @distribution_event_index_ddl := IF(
    @distribution_event_index_exists = 0,
    'ALTER TABLE s_mch_distribution_event ADD UNIQUE KEY uk_shop_promoter_type_order (shop_id, promoter_member_id, event_type, order_id)',
    'SELECT 1'
);

PREPARE distribution_event_index_stmt FROM @distribution_event_index_ddl;
EXECUTE distribution_event_index_stmt;
DEALLOCATE PREPARE distribution_event_index_stmt;
