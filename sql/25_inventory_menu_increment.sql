-- 统一库存流水：商家库存管理/流水与平台只读监管菜单。
-- 可重复执行；执行后退出并重新登录刷新动态菜单。

START TRANSACTION;

SET @mall_root := (
    SELECT id FROM mch_res
    WHERE deleted = 0 AND component = 'Layout' AND path = '/mall'
    LIMIT 1
);
SET @mall_root := COALESCE(@mall_root, (
    SELECT id FROM mch_res
    WHERE deleted = 0 AND parent_id = 0 AND (name = '商城管理' OR component = 'Layout')
    ORDER BY id
    LIMIT 1
));
SET @mall_root_new := (@mall_root IS NULL);
SET @mall_root := COALESCE(@mall_root, (SELECT COALESCE(MAX(id), 0) + 1 FROM mch_res));

INSERT INTO mch_res
    (id, type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT @mall_root, 1, 0, '商城管理', '', '/mall', 'Layout', 'ShoppingBag', 0, '', '1', 1, 0, '商家商城管理根菜单'
WHERE @mall_root_new = 1;

SET @product_group := (
    SELECT id FROM mch_res
    WHERE deleted = 0 AND component = 'Layout' AND path = '/mall/product'
    LIMIT 1
);
SET @product_group := COALESCE(@product_group, (
    SELECT id FROM mch_res
    WHERE deleted = 0 AND component = 'Layout' AND name = '商品管理' AND parent_id = @mall_root
    ORDER BY id
    LIMIT 1
));
SET @product_group_new := (@product_group IS NULL);
SET @product_group := COALESCE(@product_group, (SELECT COALESCE(MAX(id), 0) + 1 FROM mch_res));

-- 旧库根下可能已有同名“商品管理”叶子，先用临时名建组，叶子归位后再改回正式名。
INSERT INTO mch_res
    (id, type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT @product_group, 2, @mall_root, '商品管理分组', '', '/mall/product', 'Layout', 'ShoppingBag', 0, '', '1', 1, 1, '商品管理分组：分类管理/规格管理/商品管理/SKU 管理'
WHERE @product_group_new = 1;

UPDATE mch_res
SET parent_id = @product_group, path = '/mall/category', name = '分类管理', icon = 'Grid', sort = 1, visible = 1, status = '1', update_time = NOW()
WHERE deleted = 0 AND component = 'mall/category/index' AND @product_group_new = 1;
UPDATE mch_res
SET parent_id = @product_group, path = '/mall/specDef', name = '规格管理', icon = 'Operation', sort = 2, visible = 1, status = '1', update_time = NOW()
WHERE deleted = 0 AND component = 'mall/specDef/index' AND @product_group_new = 1;
UPDATE mch_res
SET parent_id = @product_group, path = '/mall/spu', name = '商品管理', icon = 'Goods', sort = 3, visible = 1, status = '1', update_time = NOW()
WHERE deleted = 0 AND component = 'mall/spu/index' AND @product_group_new = 1;
UPDATE mch_res
SET parent_id = @product_group, path = '/mall/sku', name = 'SKU 管理', icon = 'Files', sort = 4, visible = 1, status = '1', update_time = NOW()
WHERE deleted = 0 AND component = 'mall/sku/index' AND @product_group_new = 1;

UPDATE mch_res
SET parent_id = @mall_root, type = 2, name = '商品管理', path = '/mall/product', component = 'Layout', icon = 'ShoppingBag', sort = 1, visible = 1, status = '1', update_time = NOW()
WHERE deleted = 0 AND id = @product_group;

SET @mch_inventory_id := (SELECT id FROM mch_res WHERE deleted = 0 AND component = 'mall/mch-inventory/index' LIMIT 1);
SET @mch_inventory_new_id := (SELECT COALESCE(MAX(id), 0) + 1 FROM mch_res);
INSERT INTO mch_res
    (id, type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT @mch_inventory_new_id, 2, @product_group, '库存管理', '', '/mall/inventory', 'mall/mch-inventory/index', 'Box', 0, '', '1', 1, 5, 'SKU 可售/锁定库存、入库出库与盘点'
WHERE @mch_inventory_id IS NULL;
SET @mch_inventory_id := COALESCE(@mch_inventory_id, @mch_inventory_new_id);

SET @mch_ledger_id := (SELECT id FROM mch_res WHERE deleted = 0 AND component = 'mall/mch-inventory/ledger/index' LIMIT 1);
SET @mch_ledger_new_id := (SELECT COALESCE(MAX(id), 0) + 1 FROM mch_res);
INSERT INTO mch_res
    (id, type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT @mch_ledger_new_id, 2, @product_group, '库存流水', '', '/mall/inventoryLedger', 'mall/mch-inventory/ledger/index', 'Document', 0, '', '1', 1, 6, '只追加库存变更审计流水'
WHERE @mch_ledger_id IS NULL;
SET @mch_ledger_id := COALESCE(@mch_ledger_id, @mch_ledger_new_id);

UPDATE mch_res
SET parent_id = @product_group, path = '/mall/inventory', name = '库存管理', icon = 'Box', visible = 1, status = '1', sort = 5, update_time = NOW()
WHERE id = @mch_inventory_id;
UPDATE mch_res
SET parent_id = @product_group, path = '/mall/inventoryLedger', name = '库存流水', icon = 'Document', visible = 1, status = '1', sort = 6, update_time = NOW()
WHERE id = @mch_ledger_id;

SET @platform_mall_parent := (SELECT id FROM sys_res WHERE deleted = 0 AND path = '/mall' AND type = 2 LIMIT 1);
SET @platform_mall_parent := COALESCE(@platform_mall_parent, 27);
SET @inventory_seed := 2126280000000000001;

SET @platform_inventory_id := (SELECT id FROM sys_res WHERE deleted = 0 AND component = 'mall/inventory/index' LIMIT 1);
INSERT INTO sys_res
    (id, type, parent_id, group_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT @inventory_seed, 2, @platform_mall_parent, 0, '库存监管', '', '/mall/inventory', 'mall/inventory/index', 'Box', 0, '', '1', 1, @inventory_seed % 100, '平台只读查看店铺库存、异常流水与SKU下钻'
WHERE @platform_inventory_id IS NULL;
SET @platform_inventory_id := COALESCE(@platform_inventory_id, @inventory_seed);

SET @inventory_query_id := (SELECT id FROM sys_res WHERE deleted = 0 AND type = 4 AND permission = 'mall:inventory:query' LIMIT 1);
INSERT INTO sys_res
    (id, type, parent_id, group_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT @inventory_seed + 1, 4, 0, 0, '库存监管查询接口', 'mall:inventory:query', '', '', '', 0, '', '1', 1, 10, 'GET /admin/inventory/*'
WHERE @inventory_query_id IS NULL;
SET @inventory_query_id := COALESCE(@inventory_query_id, @inventory_seed + 1);

SET @inventory_notify_id := (SELECT id FROM sys_res WHERE deleted = 0 AND type = 4 AND permission = 'mall:inventory:notify' LIMIT 1);
INSERT INTO sys_res
    (id, type, parent_id, group_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT @inventory_seed + 2, 4, 0, 0, '库存核查通知接口', 'mall:inventory:notify', '', '', '', 0, '', '1', 1, 20, 'POST /admin/inventory/notify'
WHERE @inventory_notify_id IS NULL;
SET @inventory_notify_id := COALESCE(@inventory_notify_id, @inventory_seed + 2);

INSERT INTO sys_role_res (id, role_id, res_id, mount_id)
SELECT @inventory_seed + 3, 1, @platform_inventory_id, 0
WHERE @platform_inventory_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_role_res WHERE deleted = 0 AND role_id = 1 AND res_id = @platform_inventory_id AND mount_id = 0);
INSERT INTO sys_role_res (id, role_id, res_id, mount_id)
SELECT @inventory_seed + 4, 1, @inventory_query_id, 0
WHERE @inventory_query_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_role_res WHERE deleted = 0 AND role_id = 1 AND res_id = @inventory_query_id AND mount_id = 0);
INSERT INTO sys_role_res (id, role_id, res_id, mount_id)
SELECT @inventory_seed + 5, 1, @inventory_notify_id, 0
WHERE @inventory_notify_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_role_res WHERE deleted = 0 AND role_id = 1 AND res_id = @inventory_notify_id AND mount_id = 0);

INSERT INTO sys_res_mount (view_res_id, api_res_id, sort, remark)
SELECT @platform_inventory_id, @inventory_query_id, 10, '库存监管查询接口'
WHERE @platform_inventory_id IS NOT NULL AND @inventory_query_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_res_mount WHERE deleted = 0 AND view_res_id = @platform_inventory_id AND api_res_id = @inventory_query_id);
INSERT INTO sys_res_mount (view_res_id, api_res_id, sort, remark)
SELECT @platform_inventory_id, @inventory_notify_id, 20, '库存核查通知接口'
WHERE @platform_inventory_id IS NOT NULL AND @inventory_notify_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_res_mount WHERE deleted = 0 AND view_res_id = @platform_inventory_id AND api_res_id = @inventory_notify_id);

COMMIT;
