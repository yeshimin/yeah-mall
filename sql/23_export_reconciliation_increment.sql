-- 订单、结算、分销导出对账增量。仅落盘，不自动执行；执行后重新登录刷新资源。
-- 平台角色 1 幂等授权；商家 mch_res 无角色关联，visible=1/status='1' 即可见。
START TRANSACTION;

SET @export_seed_id := CAST(
    (UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000 - 1288834974657) * 4194304 + 3500 AS UNSIGNED
);
SET @mall_parent_id := (SELECT parent_id FROM sys_res WHERE deleted = 0 AND component = 'mall/member/index' LIMIT 1);

-- 平台订单简洁列表菜单。
SET @admin_order_menu_id := (SELECT id FROM sys_res WHERE deleted = 0 AND component = 'mall/admin-order/index' LIMIT 1);
INSERT INTO sys_res
    (id, type, parent_id, group_id, name, permission, path, component, icon,
     is_link, link_url, status, visible, sort, remark)
SELECT @export_seed_id + 1, 2, COALESCE(@mall_parent_id, 27), 0,
       '平台订单', 'mall:order:query', '/mall/admin-order', 'mall/admin-order/index', 'Tickets',
       0, '', '1', 1, 11, '平台订单查询、脱敏展示与对账导出'
WHERE @admin_order_menu_id IS NULL;
SET @admin_order_menu_id := (SELECT id FROM sys_res WHERE deleted = 0 AND component = 'mall/admin-order/index' LIMIT 1);
INSERT INTO sys_role_res (id, role_id, res_id, mount_id)
SELECT @export_seed_id + 2, 1, @admin_order_menu_id, 0
WHERE @admin_order_menu_id IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM sys_role_res WHERE deleted = 0 AND role_id = 1 AND res_id = @admin_order_menu_id AND mount_id = 0
);

-- 平台导出权限与页面挂载。
SET @order_export_id := (SELECT id FROM sys_res WHERE deleted = 0 AND type = 4 AND permission = 'mall:order:export' LIMIT 1);
INSERT INTO sys_res
    (id, type, parent_id, group_id, name, permission, path, component, icon,
     is_link, link_url, status, visible, sort, remark)
SELECT @export_seed_id + 3, 4, 0, 0, '订单导出接口', 'mall:order:export', '', '', '',
       0, '', '1', 1, 10, 'GET /mch/order/export, /admin/order/export'
WHERE @order_export_id IS NULL;
SET @order_export_id := (SELECT id FROM sys_res WHERE deleted = 0 AND type = 4 AND permission = 'mall:order:export' LIMIT 1);
INSERT INTO sys_role_res (id, role_id, res_id, mount_id)
SELECT @export_seed_id + 4, 1, @order_export_id, 0
WHERE @order_export_id IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM sys_role_res WHERE deleted = 0 AND role_id = 1 AND res_id = @order_export_id AND mount_id = 0
);
INSERT INTO sys_res_mount (view_res_id, api_res_id, sort, remark)
SELECT @admin_order_menu_id, @order_export_id, 10, '平台订单导出'
WHERE @admin_order_menu_id IS NOT NULL AND @order_export_id IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM sys_res_mount WHERE deleted = 0 AND view_res_id = @admin_order_menu_id AND api_res_id = @order_export_id
);

SET @settlement_export_id := (SELECT id FROM sys_res WHERE deleted = 0 AND type = 4 AND permission = 'mall:settlement:export' LIMIT 1);
INSERT INTO sys_res
    (id, type, parent_id, group_id, name, permission, path, component, icon,
     is_link, link_url, status, visible, sort, remark)
SELECT @export_seed_id + 5, 4, 0, 0, '结算导出接口', 'mall:settlement:export', '', '', '',
       0, '', '1', 1, 10, 'GET /mch/settlement/export, /admin/settlement/export'
WHERE @settlement_export_id IS NULL;
SET @settlement_export_id := (SELECT id FROM sys_res WHERE deleted = 0 AND type = 4 AND permission = 'mall:settlement:export' LIMIT 1);
INSERT INTO sys_role_res (id, role_id, res_id, mount_id)
SELECT @export_seed_id + 6, 1, @settlement_export_id, 0
WHERE @settlement_export_id IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM sys_role_res WHERE deleted = 0 AND role_id = 1 AND res_id = @settlement_export_id AND mount_id = 0
);
INSERT INTO sys_res_mount (view_res_id, api_res_id, sort, remark)
SELECT id, @settlement_export_id, 20, '结算对账导出' FROM sys_res
WHERE deleted = 0 AND component = 'mall/settlement/index' AND NOT EXISTS (
    SELECT 1 FROM sys_res_mount WHERE deleted = 0 AND view_res_id = sys_res.id AND api_res_id = @settlement_export_id
);

SET @distribution_export_id := (SELECT id FROM sys_res WHERE deleted = 0 AND type = 4 AND permission = 'mall:distribution:export' LIMIT 1);
INSERT INTO sys_res
    (id, type, parent_id, group_id, name, permission, path, component, icon,
     is_link, link_url, status, visible, sort, remark)
SELECT @export_seed_id + 7, 4, 0, 0, '分销导出接口', 'mall:distribution:export', '', '', '',
       0, '', '1', 1, 10, 'GET /mch|/admin/distribution/commissions|payouts/export'
WHERE @distribution_export_id IS NULL;
SET @distribution_export_id := (SELECT id FROM sys_res WHERE deleted = 0 AND type = 4 AND permission = 'mall:distribution:export' LIMIT 1);
INSERT INTO sys_role_res (id, role_id, res_id, mount_id)
SELECT @export_seed_id + 8, 1, @distribution_export_id, 0
WHERE @distribution_export_id IS NOT NULL AND NOT EXISTS (
    SELECT 1 FROM sys_role_res WHERE deleted = 0 AND role_id = 1 AND res_id = @distribution_export_id AND mount_id = 0
);
INSERT INTO sys_res_mount (view_res_id, api_res_id, sort, remark)
SELECT id, @distribution_export_id, 20, '分销佣金与打款导出' FROM sys_res
WHERE deleted = 0 AND component = 'mall/distribution/index' AND NOT EXISTS (
    SELECT 1 FROM sys_res_mount WHERE deleted = 0 AND view_res_id = sys_res.id AND api_res_id = @distribution_export_id
);

-- 商家导出资源，独立权限码。
INSERT INTO mch_res (type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT 4, 0, '商家订单导出接口', 'mall:order:export', '', '', '', 0, '', '1', 1, 10, 'GET /mch/order/export'
WHERE NOT EXISTS (SELECT 1 FROM mch_res WHERE deleted = 0 AND permission = 'mall:order:export');
INSERT INTO mch_res (type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT 4, 0, '商家结算导出接口', 'mall:settlement:export', '', '', '', 0, '', '1', 1, 20, 'GET /mch/settlement/export'
WHERE NOT EXISTS (SELECT 1 FROM mch_res WHERE deleted = 0 AND permission = 'mall:settlement:export');
INSERT INTO mch_res (type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT 4, 0, '商家分销导出接口', 'mall:distribution:export', '', '', '', 0, '', '1', 1, 30, 'GET /mch/distribution/commissions/export, /payouts/export'
WHERE NOT EXISTS (SELECT 1 FROM mch_res WHERE deleted = 0 AND permission = 'mall:distribution:export');

COMMIT;
