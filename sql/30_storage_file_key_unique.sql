-- 存储 Key 唯一约束：请人工确认后执行，程序不会自动执行。
-- 生成列仅对未删除记录保留 file_key，逻辑删除记录不参与唯一约束。
-- 若存在重复的未删除记录，脚本明确报错，不删除、不合并任何数据。

SET @column_count := (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'sys_storage'
      AND column_name = 'active_file_key'
);

SET @sql := IF(@column_count = 0,
    'ALTER TABLE sys_storage ADD COLUMN active_file_key VARCHAR(255) GENERATED ALWAYS AS (CASE WHEN deleted = 0 THEN file_key ELSE NULL END) STORED COMMENT ''未删除存储文件Key，用于唯一约束''',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @index_count := (
    SELECT COUNT(DISTINCT index_name)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'sys_storage'
      AND index_name = 'uk_sys_storage_active_file_key'
);

SET @sql := IF(@index_count = 0,
    'ALTER TABLE sys_storage ADD UNIQUE KEY uk_sys_storage_active_file_key (active_file_key)',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
