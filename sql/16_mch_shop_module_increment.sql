-- 商家「店铺管理」增量：请人工确认后执行，程序不会自动执行。
-- 适用：已执行过 00 种子及后续任意增量之后，直接执行本脚本即可，幂等可重复。
-- 配套代码：
--   1) BannerEntity / BannerCreateDto / BannerUpdateDto 新增 title、sort、isEnabled；
--   2) 商家轮播图列表支持标题、排序、启停；
--   3) App 店铺 Banner 仅返回启用项，并按 sort、id 升序；
--   4) DeliveryProvider 创建/更新支持 isPopular，修复 setPopular 误调用 setDefault。
-- 说明：
--   1) s_banner 增加 title/sort/is_enabled，历史数据回填标题（优先店铺名）并默认启用；
--   2) 列存在性按 information_schema 判断，重复执行不报错；
--   3) 执行后需重新构建并重启 yeah-app / yeah-merchant。

-- ---------- s_banner.title ----------
SET @col_exists := (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_banner' AND column_name = 'title');
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE s_banner ADD COLUMN title varchar(64) NOT NULL DEFAULT '''' COMMENT ''轮播标题'' AFTER image_url',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- s_banner.sort ----------
SET @col_exists := (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_banner' AND column_name = 'sort');
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE s_banner ADD COLUMN sort int(11) NOT NULL DEFAULT 1 COMMENT ''排序：大于等于1，越小越靠前'' AFTER title',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- s_banner.is_enabled ----------
SET @col_exists := (SELECT COUNT(*) FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_banner' AND column_name = 'is_enabled');
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE s_banner ADD COLUMN is_enabled tinyint(1) NOT NULL DEFAULT 1 COMMENT ''是否启用：1-启用，0-禁用'' AFTER sort',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- s_banner index ----------
SET @idx_exists := (SELECT COUNT(*) FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 's_banner' AND index_name = 'idx_s_banner_enabled_sort');
SET @ddl := IF(@idx_exists = 0,
    'ALTER TABLE s_banner ADD KEY idx_s_banner_enabled_sort (is_enabled, sort, id)',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------- 历史数据回填标题 ----------
UPDATE s_banner b
LEFT JOIN s_shop s ON s.id = b.shop_id AND s.deleted = 0
SET b.title = CONCAT(COALESCE(NULLIF(s.shop_name, ''), '店铺'), '轮播图')
WHERE b.deleted = 0 AND (b.title IS NULL OR b.title = '');