-- 退款 MQ 快速处理与 Job 补偿调度字段：请人工确认后执行，程序不会自动执行。

-- 若此查询返回记录，需先人工处理重复退款单号，再执行后续 ALTER TABLE。
SELECT refund_no, COUNT(*) AS refund_count
FROM s_order_refund
GROUP BY refund_no
HAVING COUNT(*) > 1;

SET @refund_dispatch_status_exists := (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 's_order_refund'
      AND column_name = 'dispatch_status'
);
SET @refund_dispatch_status_ddl := IF(
    @refund_dispatch_status_exists = 0,
    'ALTER TABLE s_order_refund
        ADD COLUMN dispatch_status VARCHAR(16) NOT NULL DEFAULT ''COMPLETED''
        COMMENT ''退款请求调度状态：PENDING、PROCESSING、SUBMITTED、RETRY、FAILED、COMPLETED''
        AFTER real_refund_amount',
    'SELECT 1'
);
PREPARE refund_dispatch_status_stmt FROM @refund_dispatch_status_ddl;
EXECUTE refund_dispatch_status_stmt;
DEALLOCATE PREPARE refund_dispatch_status_stmt;

SET @refund_next_process_time_exists := (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 's_order_refund'
      AND column_name = 'next_process_time'
);
SET @refund_next_process_time_ddl := IF(
    @refund_next_process_time_exists = 0,
    'ALTER TABLE s_order_refund
        ADD COLUMN next_process_time DATETIME DEFAULT NULL
        COMMENT ''下次可处理时间，同时作为处理租约截止时间''
        AFTER dispatch_status',
    'SELECT 1'
);
PREPARE refund_next_process_time_stmt FROM @refund_next_process_time_ddl;
EXECUTE refund_next_process_time_stmt;
DEALLOCATE PREPARE refund_next_process_time_stmt;

SET @refund_request_count_exists := (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 's_order_refund'
      AND column_name = 'request_count'
);
SET @refund_request_count_ddl := IF(
    @refund_request_count_exists = 0,
    'ALTER TABLE s_order_refund
        ADD COLUMN request_count INT NOT NULL DEFAULT 0
        COMMENT ''调用微信退款申请接口次数''
        AFTER next_process_time',
    'SELECT 1'
);
PREPARE refund_request_count_stmt FROM @refund_request_count_ddl;
EXECUTE refund_request_count_stmt;
DEALLOCATE PREPARE refund_request_count_stmt;

SET @refund_last_error_exists := (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 's_order_refund'
      AND column_name = 'last_error'
);
SET @refund_last_error_ddl := IF(
    @refund_last_error_exists = 0,
    'ALTER TABLE s_order_refund
        ADD COLUMN last_error VARCHAR(64) NOT NULL DEFAULT ''''
        COMMENT ''最近一次处理失败的异常类型''
        AFTER request_count',
    'SELECT 1'
);
PREPARE refund_last_error_stmt FROM @refund_last_error_ddl;
EXECUTE refund_last_error_stmt;
DEALLOCATE PREPARE refund_last_error_stmt;

SET @refund_processing_token_exists := (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 's_order_refund'
      AND column_name = 'processing_token'
);
SET @refund_processing_token_ddl := IF(
    @refund_processing_token_exists = 0,
    'ALTER TABLE s_order_refund
        ADD COLUMN processing_token VARCHAR(64) NOT NULL DEFAULT ''''
        COMMENT ''当前处理者令牌，用于校验任务租约所有权''
        AFTER last_error',
    'SELECT 1'
);
PREPARE refund_processing_token_stmt FROM @refund_processing_token_ddl;
EXECUTE refund_processing_token_stmt;
DEALLOCATE PREPARE refund_processing_token_stmt;

SET @refund_no_unique_index_exists := (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 's_order_refund'
      AND index_name = 'uk_refund_no'
);
SET @refund_no_unique_index_ddl := IF(
    @refund_no_unique_index_exists = 0,
    'ALTER TABLE s_order_refund ADD UNIQUE KEY uk_refund_no (refund_no)',
    'SELECT 1'
);
PREPARE refund_no_unique_index_stmt FROM @refund_no_unique_index_ddl;
EXECUTE refund_no_unique_index_stmt;
DEALLOCATE PREPARE refund_no_unique_index_stmt;

SET @refund_order_create_index_exists := (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 's_order_refund'
      AND index_name = 'idx_order_create'
);
SET @refund_order_create_index_ddl := IF(
    @refund_order_create_index_exists = 0,
    'ALTER TABLE s_order_refund ADD KEY idx_order_create (order_id, create_time)',
    'SELECT 1'
);
PREPARE refund_order_create_index_stmt FROM @refund_order_create_index_ddl;
EXECUTE refund_order_create_index_stmt;
DEALLOCATE PREPARE refund_order_create_index_stmt;

SET @refund_dispatch_due_index_exists := (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 's_order_refund'
      AND index_name = 'idx_refund_dispatch_due'
);
SET @refund_dispatch_due_index_ddl := IF(
    @refund_dispatch_due_index_exists = 0,
    'ALTER TABLE s_order_refund ADD KEY idx_refund_dispatch_due (deleted, dispatch_status, next_process_time)',
    'SELECT 1'
);
PREPARE refund_dispatch_due_index_stmt FROM @refund_dispatch_due_index_ddl;
EXECUTE refund_dispatch_due_index_stmt;
DEALLOCATE PREPARE refund_dispatch_due_index_stmt;

-- 历史终态记录不重放；仍处于退款中的订单延迟纳入 Job 补偿。
UPDATE s_order_refund AS refund
INNER JOIN (
    SELECT order_id, MAX(id) AS latest_refund_id
    FROM s_order_refund
    WHERE deleted = 0
      AND refund_status = 'PROCESSING'
    GROUP BY order_id
) AS latest_refund ON latest_refund.latest_refund_id = refund.id
INNER JOIN s_order AS mall_order ON mall_order.id = refund.order_id
SET refund.dispatch_status = 'SUBMITTED',
    refund.next_process_time = DATE_ADD(NOW(), INTERVAL 2 MINUTE)
WHERE refund.deleted = 0
  AND mall_order.deleted = 0
  AND mall_order.status = '6'
  AND mall_order.refund_status = '2';

-- 新建退款任务由程序显式写入 PENDING。
