-- 协议与隐私菜单、接口权限。可重复执行；执行后退出并重新登录刷新资源。
START TRANSACTION;

SET @legal_menu_id := (
    SELECT id FROM sys_res
    WHERE deleted = 0 AND component = 'mall/legal/index'
    LIMIT 1
);

UPDATE sys_res
SET permission = 'mall:legal:query', update_time = NOW()
WHERE id = @legal_menu_id;

SET @legal_query_id := (
    SELECT id FROM sys_res
    WHERE deleted = 0 AND type = 4 AND permission = 'mall:legal:query'
    LIMIT 1
);
SET @legal_perm_id := (SELECT COALESCE(MAX(id), 0) + 1 FROM sys_res);
INSERT INTO sys_res
    (id, type, parent_id, group_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT @legal_perm_id, 4, 0, 0, '协议文档查询接口', 'mall:legal:query', '', '', '',
       0, '', '1', 1, 10, 'GET /admin/legalDocument/list|detail'
WHERE @legal_query_id IS NULL;
SET @legal_query_id := COALESCE(@legal_query_id, @legal_perm_id);

SET @legal_edit_id := (
    SELECT id FROM sys_res
    WHERE deleted = 0 AND type = 4 AND permission = 'mall:legal:edit'
    LIMIT 1
);
SET @legal_perm_id := (SELECT COALESCE(MAX(id), 0) + 1 FROM sys_res);
INSERT INTO sys_res
    (id, type, parent_id, group_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT @legal_perm_id, 4, 0, 0, '协议文档编辑接口', 'mall:legal:edit', '', '', '',
       0, '', '1', 1, 20, 'POST /admin/legalDocument/save'
WHERE @legal_edit_id IS NULL;
SET @legal_edit_id := COALESCE(@legal_edit_id, @legal_perm_id);

SET @legal_publish_id := (
    SELECT id FROM sys_res
    WHERE deleted = 0 AND type = 4 AND permission = 'mall:legal:publish'
    LIMIT 1
);
SET @legal_perm_id := (SELECT COALESCE(MAX(id), 0) + 1 FROM sys_res);
INSERT INTO sys_res
    (id, type, parent_id, group_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT @legal_perm_id, 4, 0, 0, '协议文档发布接口', 'mall:legal:publish', '', '', '',
       0, '', '1', 1, 30, 'POST /admin/legalDocument/publish|offline'
WHERE @legal_publish_id IS NULL;
SET @legal_publish_id := COALESCE(@legal_publish_id, @legal_perm_id);

SET @legal_delete_id := (
    SELECT id FROM sys_res
    WHERE deleted = 0 AND type = 4 AND permission = 'mall:legal:delete'
    LIMIT 1
);
SET @legal_perm_id := (SELECT COALESCE(MAX(id), 0) + 1 FROM sys_res);
INSERT INTO sys_res
    (id, type, parent_id, group_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT @legal_perm_id, 4, 0, 0, '协议文档删除接口', 'mall:legal:delete', '', '', '',
       0, '', '1', 1, 40, 'POST /admin/legalDocument/delete'
WHERE @legal_delete_id IS NULL;
SET @legal_delete_id := COALESCE(@legal_delete_id, @legal_perm_id);

SET @legal_role_id := (SELECT COALESCE(MAX(id), 0) + 1 FROM sys_role_res);
INSERT INTO sys_role_res (id, role_id, res_id, mount_id)
SELECT @legal_role_id, 1, @legal_menu_id, 0
WHERE @legal_menu_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_role_res WHERE deleted = 0 AND role_id = 1 AND res_id = @legal_menu_id AND mount_id = 0);
SET @legal_role_id := (SELECT COALESCE(MAX(id), 0) + 1 FROM sys_role_res);
INSERT INTO sys_role_res (id, role_id, res_id, mount_id)
SELECT @legal_role_id, 1, @legal_query_id, 0
WHERE @legal_query_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_role_res WHERE deleted = 0 AND role_id = 1 AND res_id = @legal_query_id AND mount_id = 0);
SET @legal_role_id := (SELECT COALESCE(MAX(id), 0) + 1 FROM sys_role_res);
INSERT INTO sys_role_res (id, role_id, res_id, mount_id)
SELECT @legal_role_id, 1, @legal_edit_id, 0
WHERE @legal_edit_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_role_res WHERE deleted = 0 AND role_id = 1 AND res_id = @legal_edit_id AND mount_id = 0);
SET @legal_role_id := (SELECT COALESCE(MAX(id), 0) + 1 FROM sys_role_res);
INSERT INTO sys_role_res (id, role_id, res_id, mount_id)
SELECT @legal_role_id, 1, @legal_publish_id, 0
WHERE @legal_publish_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_role_res WHERE deleted = 0 AND role_id = 1 AND res_id = @legal_publish_id AND mount_id = 0);
SET @legal_role_id := (SELECT COALESCE(MAX(id), 0) + 1 FROM sys_role_res);
INSERT INTO sys_role_res (id, role_id, res_id, mount_id)
SELECT @legal_role_id, 1, @legal_delete_id, 0
WHERE @legal_delete_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_role_res WHERE deleted = 0 AND role_id = 1 AND res_id = @legal_delete_id AND mount_id = 0);

INSERT INTO sys_res_mount (view_res_id, api_res_id, sort, remark)
SELECT @legal_menu_id, @legal_query_id, 10, '协议文档查询接口'
WHERE @legal_menu_id IS NOT NULL AND @legal_query_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_res_mount WHERE deleted = 0 AND view_res_id = @legal_menu_id AND api_res_id = @legal_query_id);
INSERT INTO sys_res_mount (view_res_id, api_res_id, sort, remark)
SELECT @legal_menu_id, @legal_edit_id, 20, '协议文档编辑接口'
WHERE @legal_menu_id IS NOT NULL AND @legal_edit_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_res_mount WHERE deleted = 0 AND view_res_id = @legal_menu_id AND api_res_id = @legal_edit_id);
INSERT INTO sys_res_mount (view_res_id, api_res_id, sort, remark)
SELECT @legal_menu_id, @legal_publish_id, 30, '协议文档发布接口'
WHERE @legal_menu_id IS NOT NULL AND @legal_publish_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_res_mount WHERE deleted = 0 AND view_res_id = @legal_menu_id AND api_res_id = @legal_publish_id);
INSERT INTO sys_res_mount (view_res_id, api_res_id, sort, remark)
SELECT @legal_menu_id, @legal_delete_id, 40, '协议文档删除接口'
WHERE @legal_menu_id IS NOT NULL AND @legal_delete_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_res_mount WHERE deleted = 0 AND view_res_id = @legal_menu_id AND api_res_id = @legal_delete_id);

COMMIT;