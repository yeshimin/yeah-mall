-- 商品视频店铺开关、SPU视频字段与MP4上传/公开预览配置。
-- 可重复执行；执行后重启后端，并在平台后台“系统参数”中刷新参数缓存。

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_shop ADD COLUMN video_enabled TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''是否展示商品视频'' AFTER is_open',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_shop' AND column_name = 'video_enabled');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_product_spu ADD COLUMN video_file_key VARCHAR(64) NULL COMMENT ''商品视频文件key'' AFTER main_image',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_product_spu' AND column_name = 'video_file_key');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_product_spu ADD COLUMN video_cover_file_key VARCHAR(64) NULL COMMENT ''商品视频封面文件key'' AFTER video_file_key',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_product_spu' AND column_name = 'video_cover_file_key');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE sys_config
SET config_value = '50'
WHERE deleted = 0 AND config_key = 'admin.storage.upload.max-size-mb';

UPDATE sys_config
SET config_value = 'jpg,jpeg,png,webp,mp4,pdf,txt,doc,docx,xls,xlsx,zip'
WHERE deleted = 0 AND config_key = 'admin.storage.upload.allowed-extensions';

UPDATE sys_config
SET config_value = 'image/jpeg,image/png,image/webp,video/mp4,application/pdf,text/plain,application/msword,application/vnd.openxmlformats-officedocument.wordprocessingml.document,application/vnd.ms-excel,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet,application/zip,application/x-zip-compressed'
WHERE deleted = 0 AND config_key = 'admin.storage.upload.allowed-mime-types';

UPDATE sys_config
SET config_value = 'jpg,jpeg,png,webp,mp4'
WHERE deleted = 0 AND config_key = 'admin.storage.upload.public-preview.allowed-extensions';

SET @video_config_seed_id := CAST(
    (UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000 - 1288834974657) * 4194304 + 4000 AS UNSIGNED
);

INSERT INTO sys_config
    (id, group_code, config_key, config_name, config_value, value_type, status, public_access, sort, remark)
SELECT @video_config_seed_id, 'admin.storage', 'admin.storage.upload.max-size-mb',
       '管理后台上传文件最大大小（MB）', '50', 3, '1', 0, 1, '商品视频最大50MB'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_config WHERE deleted = 0 AND config_key = 'admin.storage.upload.max-size-mb'
);

INSERT INTO sys_config
    (id, group_code, config_key, config_name, config_value, value_type, status, public_access, sort, remark)
SELECT @video_config_seed_id + 1, 'admin.storage', 'admin.storage.upload.allowed-extensions',
       '管理后台上传允许扩展名', 'jpg,jpeg,png,webp,mp4,pdf,txt,doc,docx,xls,xlsx,zip', 1, '1', 0, 2,
       '多个值使用逗号分隔'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_config WHERE deleted = 0 AND config_key = 'admin.storage.upload.allowed-extensions'
);

INSERT INTO sys_config
    (id, group_code, config_key, config_name, config_value, value_type, status, public_access, sort, remark)
SELECT @video_config_seed_id + 2, 'admin.storage', 'admin.storage.upload.allowed-mime-types',
       '管理后台上传允许MIME类型',
       'image/jpeg,image/png,image/webp,video/mp4,application/pdf,text/plain,application/msword,application/vnd.openxmlformats-officedocument.wordprocessingml.document,application/vnd.ms-excel,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet,application/zip,application/x-zip-compressed',
       1, '1', 0, 3, '多个值使用逗号分隔'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_config WHERE deleted = 0 AND config_key = 'admin.storage.upload.allowed-mime-types'
);

INSERT INTO sys_config
    (id, group_code, config_key, config_name, config_value, value_type, status, public_access, sort, remark)
SELECT @video_config_seed_id + 3, 'admin.storage', 'admin.storage.upload.public-preview.allowed-extensions',
       '管理后台允许公开预览扩展名', 'jpg,jpeg,png,webp,mp4', 1, '1', 0, 4, '多个值使用逗号分隔'
WHERE NOT EXISTS (
    SELECT 1 FROM sys_config WHERE deleted = 0 AND config_key = 'admin.storage.upload.public-preview.allowed-extensions'
);
