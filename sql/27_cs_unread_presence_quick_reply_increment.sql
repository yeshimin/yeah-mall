-- 客服未读、已读游标、客户端幂等与商家快捷回复增量。
-- 可重复执行；本文件仅提供迁移脚本，不在本次任务中执行。

CREATE TABLE IF NOT EXISTS s_cs_quick_reply (
    id BIGINT NOT NULL COMMENT '主键ID',
    delete_time DATETIME NOT NULL DEFAULT '9999-12-31 23:59:59' COMMENT '删除时间',
    deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '创建者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    update_by VARCHAR(32) NOT NULL DEFAULT '' COMMENT '更新者',
    mch_id BIGINT NOT NULL COMMENT '商家ID',
    shop_id BIGINT NOT NULL COMMENT '店铺ID',
    content VARCHAR(500) NOT NULL COMMENT '快捷回复内容',
    sort INT NOT NULL DEFAULT 0 COMMENT '排序，越小越靠前',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1启用，0停用',
    PRIMARY KEY (id),
    KEY idx_mch_shop_status_sort (mch_id, shop_id, status, sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商家客服快捷回复';

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_cs_conversation ADD COLUMN member_unread_count INT NOT NULL DEFAULT 0 COMMENT ''会员未读数'' AFTER last_message_time',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_cs_conversation' AND column_name = 'member_unread_count');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_cs_conversation ADD COLUMN mch_unread_count INT NOT NULL DEFAULT 0 COMMENT ''商家未读数'' AFTER member_unread_count',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_cs_conversation' AND column_name = 'mch_unread_count');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_cs_conversation ADD COLUMN member_last_read_message_id BIGINT NULL COMMENT ''会员最后已读消息ID'' AFTER mch_unread_count',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_cs_conversation' AND column_name = 'member_last_read_message_id');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_cs_conversation ADD COLUMN mch_last_read_message_id BIGINT NULL COMMENT ''商家最后已读消息ID'' AFTER member_last_read_message_id',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_cs_conversation' AND column_name = 'mch_last_read_message_id');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_cs_conversation ADD KEY idx_member_unread (member_id, deleted, member_unread_count)',
    'SELECT 1') FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 's_cs_conversation' AND index_name = 'idx_member_unread');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_cs_conversation ADD KEY idx_mch_unread (mch_id, deleted, mch_unread_count)',
    'SELECT 1') FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 's_cs_conversation' AND index_name = 'idx_mch_unread');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_cs_message ADD COLUMN client_msg_id VARCHAR(64) NULL COMMENT ''客户端防重复发送ID'' AFTER msg_type',
    'SELECT 1') FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 's_cs_message' AND column_name = 'client_msg_id');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_cs_message ADD UNIQUE KEY uk_conversation_direction_client_msg (conversation_id, msg_direction, client_msg_id)',
    'SELECT 1') FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 's_cs_message' AND index_name = 'uk_conversation_direction_client_msg');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql := (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE s_cs_message ADD KEY idx_conversation_from_id (conversation_id, msg_from, id)',
    'SELECT 1') FROM information_schema.statistics
    WHERE table_schema = DATABASE() AND table_name = 's_cs_message' AND index_name = 'idx_conversation_from_id');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
