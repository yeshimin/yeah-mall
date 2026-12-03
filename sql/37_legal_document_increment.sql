-- 法律文档版本与同意记录；移除旧 sys_config 协议正文。
-- 可重复执行；执行后重启后端并退出重新登录刷新平台菜单。

START TRANSACTION;

CREATE TABLE IF NOT EXISTS s_legal_document (
    id BIGINT NOT NULL COMMENT '主键ID',
    doc_type VARCHAR(32) NOT NULL COMMENT '文档类型',
    scope VARCHAR(16) NOT NULL DEFAULT 'PLATFORM' COMMENT '作用域',
    shop_id BIGINT NOT NULL DEFAULT 0 COMMENT '店铺ID；平台文档为0',
    title VARCHAR(128) NOT NULL COMMENT '标题',
    content MEDIUMTEXT NOT NULL COMMENT '富文本正文',
    version_no VARCHAR(32) NOT NULL COMMENT '版本号',
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/PUBLISHED/OFFLINE',
    effective_time DATETIME NULL COMMENT '生效时间',
    published_time DATETIME NULL COMMENT '发布时间',
    delete_time DATETIME NULL COMMENT '删除时间',
    deleted INT NOT NULL DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by VARCHAR(64) NOT NULL DEFAULT '' COMMENT '创建者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
    update_by VARCHAR(64) NOT NULL DEFAULT '' COMMENT '更新者',
    PRIMARY KEY (id),
    UNIQUE KEY uk_legal_document_version (scope, shop_id, doc_type, version_no),
    KEY idx_legal_document_current (scope, doc_type, status, effective_time)
) ENGINE=InnoDB COMMENT='法律文档版本';

CREATE TABLE IF NOT EXISTS s_legal_consent (
    id BIGINT NOT NULL COMMENT '主键ID',
    member_id BIGINT NOT NULL COMMENT '会员ID',
    doc_type VARCHAR(32) NOT NULL COMMENT '文档类型',
    doc_version_id BIGINT NOT NULL COMMENT '文档版本ID',
    version_no VARCHAR(32) NOT NULL COMMENT '版本号',
    scope VARCHAR(16) NOT NULL DEFAULT 'PLATFORM' COMMENT '作用域',
    shop_id BIGINT NOT NULL DEFAULT 0 COMMENT '店铺ID',
    app_target VARCHAR(32) NOT NULL DEFAULT '' COMMENT 'App目标',
    terminal VARCHAR(32) NOT NULL DEFAULT '' COMMENT '终端',
    agreed_at DATETIME NOT NULL COMMENT '同意时间',
    ip VARCHAR(64) NOT NULL DEFAULT '' COMMENT 'IP',
    user_agent VARCHAR(255) NOT NULL DEFAULT '' COMMENT 'User-Agent',
    delete_time DATETIME NULL COMMENT '删除时间',
    deleted INT NOT NULL DEFAULT 0 COMMENT '是否删除',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by VARCHAR(64) NOT NULL DEFAULT '' COMMENT '创建者',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
    update_by VARCHAR(64) NOT NULL DEFAULT '' COMMENT '更新者',
    PRIMARY KEY (id),
    UNIQUE KEY uk_legal_consent_member_version (member_id, doc_version_id)
) ENGINE=InnoDB COMMENT='法律文档同意记录';

UPDATE sys_config
SET deleted = 1, delete_time = NOW()
WHERE deleted = 0
  AND config_key IN ('app.about.content', 'app.service-agreement.content', 'app.privacy-policy.content');

SET @platform_mall_parent := (
    SELECT id FROM sys_res
    WHERE deleted = 0 AND path = '/mall' AND type = 2
    LIMIT 1
);
SET @legal_menu := (
    SELECT id FROM sys_res
    WHERE deleted = 0 AND component = 'mall/legal/index'
    LIMIT 1
);
SET @legal_new_id := (SELECT COALESCE(MAX(id), 0) + 1 FROM sys_res);

INSERT INTO sys_res
    (id, type, parent_id, group_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT @legal_new_id, 2, COALESCE(@platform_mall_parent, 0), 0, '协议与隐私', '', '/mall/legal',
       'mall/legal/index', 'Document', 0, '', '1', 1, 90, '平台维护服务协议、隐私政策和关于我们版本'
WHERE @legal_menu IS NULL;

UPDATE sys_res
SET parent_id = COALESCE(@platform_mall_parent, 0), name = '协议与隐私', path = '/mall/legal',
    component = 'mall/legal/index', icon = 'Document', visible = 1, status = '1', sort = 90, update_time = NOW()
WHERE deleted = 0 AND component = 'mall/legal/index';

COMMIT;