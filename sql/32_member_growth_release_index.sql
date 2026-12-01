-- 会员成长值到期发放扫描索引，可重复执行。
-- 匹配 deleted/status/refund_status 等值条件与 receive_time/id 游标排序。

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_order ADD INDEX idx_growth_release_scan (deleted, status, refund_status, receive_time, id)',
    'SELECT 1') FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 's_order' AND index_name = 'idx_growth_release_scan');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
