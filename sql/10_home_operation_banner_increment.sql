-- 平台 Banner 排序与启停增量：请人工确认后执行，程序不会自动执行。

START TRANSACTION;

SET @plat_banner_sort_exists := (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'plat_banner'
      AND column_name = 'sort'
);
SET @plat_banner_sort_ddl := IF(
    @plat_banner_sort_exists = 0,
    'ALTER TABLE plat_banner
        ADD COLUMN sort INT NOT NULL DEFAULT 1
        COMMENT ''排序：大于等于1，越小越靠前''
        AFTER image_url',
    'SELECT 1'
);
PREPARE plat_banner_sort_stmt FROM @plat_banner_sort_ddl;
EXECUTE plat_banner_sort_stmt;
DEALLOCATE PREPARE plat_banner_sort_stmt;

SET @plat_banner_is_enabled_exists := (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'plat_banner'
      AND column_name = 'is_enabled'
);
SET @plat_banner_is_enabled_ddl := IF(
    @plat_banner_is_enabled_exists = 0,
    'ALTER TABLE plat_banner
        ADD COLUMN is_enabled TINYINT(1) NOT NULL DEFAULT 1
        COMMENT ''是否启用：1-启用，0-禁用''
        AFTER sort',
    'SELECT 1'
);
PREPARE plat_banner_is_enabled_stmt FROM @plat_banner_is_enabled_ddl;
EXECUTE plat_banner_is_enabled_stmt;
DEALLOCATE PREPARE plat_banner_is_enabled_stmt;

SET @plat_banner_enabled_sort_index_exists := (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'plat_banner'
      AND index_name = 'idx_plat_banner_enabled_sort'
);
SET @plat_banner_enabled_sort_index_ddl := IF(
    @plat_banner_enabled_sort_index_exists = 0,
    'ALTER TABLE plat_banner ADD KEY idx_plat_banner_enabled_sort (is_enabled, sort, id)',
    'SELECT 1'
);
PREPARE plat_banner_enabled_sort_index_stmt FROM @plat_banner_enabled_sort_index_ddl;
EXECUTE plat_banner_enabled_sort_index_stmt;
DEALLOCATE PREPARE plat_banner_enabled_sort_index_stmt;

COMMIT;
