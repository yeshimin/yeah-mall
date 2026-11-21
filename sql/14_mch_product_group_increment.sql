-- 商家「商品管理」父菜单恢复增量（取代 13_mch_product_menu_order_increment.sql）。
-- 适用：已执行过 00 种子 / 03 / 04 / 08 / 11 / 12 / 13 任意旧版本之后，直接执行本脚本即可，幂等可重复。
-- 目标结构（与原型 merchantSections 一致）：
--   商城管理(/mall)
--     1 商品管理(/mall/product，分组容器)
--         1 分类管理(/mall/category)  2 规格管理(/mall/specDef)  3 商品管理(/mall/spu)  4 SKU 管理(/mall/sku)
--     2+ 其余根下节点（交易服务/优惠券管理/秒杀管理/拼团管理/店铺管理/资金结算等）保持现有相对顺序顺延。
-- 说明：
--   1) 分组沿用种子既有写法 type=2、component=Layout（参照秒杀管理 id=10），前端渲染为 el-sub-menu。
--   2) 四项叶子改用绝对路径 /mall/*：挂到分组后若仍用相对路径，路由会被拼成 /mall/product/xxx 而失效。
--   3) 分组先以临时名「商品管理分组」插入，待叶子归位后再改名「商品管理」，
--      规避 (parent_id,name) 可能的唯一约束（根下已有同名叶子）；临时名只存在于本事务内。
--   4) 新建节点显式取 MAX(id)+1，兼容 id 非自增的库；已存在则复用，不会重复建组。
--   5) SKU 节点存在性兜底：只跑过 04 的库可能没有 SKU 菜单，这里补到分组下 sort=4。
--   6) 末尾把「除商品管理分组外」的根下子节点按现有 sort,id 相对顺序重排为 2..N，消除旧版 sort 冲突。
--   7) 商家无角色资源关联表，visible=1 且 status='1' 即对商家主体可见。
--   8) 执行后请退出并重新登录，刷新动态菜单与面包屑（商城管理 › 商品管理 › X）。

START TRANSACTION;

-- 商城管理根菜单（component=Layout、path=/mall 的顶级节点，种子 id=1）。
SET @mall_root := (SELECT id FROM mch_res WHERE deleted = 0 AND component = 'Layout' AND path = '/mall' LIMIT 1);

-- ---------- 1. 定位商品管理分组（优先按路径，其次兼容旧版同名分组） ----------
SET @grp_id := (SELECT id FROM mch_res WHERE deleted = 0 AND component = 'Layout' AND path = '/mall/product' LIMIT 1);
SET @grp_id := COALESCE(@grp_id, (SELECT id FROM mch_res WHERE deleted = 0 AND component = 'Layout' AND name = '商品管理' AND parent_id = @mall_root LIMIT 1));
SET @grp_new := (@grp_id IS NULL);
SET @grp_id := COALESCE(@grp_id, (SELECT COALESCE(MAX(id), 0) + 1 FROM mch_res));

INSERT INTO mch_res (id, type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT @grp_id, 2, @mall_root, '商品管理分组', '', '/mall/product', 'Layout', 'ShoppingBag', 0, '', '1', 1, 1, '商品管理分组：分类管理/规格管理/商品管理/SKU 管理'
WHERE @grp_new = 1;

-- ---------- 2. SKU 叶子兜底（挂到分组下） ----------
SET @sku_id := (SELECT id FROM mch_res WHERE deleted = 0 AND component = 'mall/sku/index' LIMIT 1);
SET @sku_new_id := (SELECT COALESCE(MAX(id), 0) + 1 FROM mch_res);
INSERT INTO mch_res (id, type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT @sku_new_id, 2, @grp_id, 'SKU 管理', '', '/mall/sku', 'mall/sku/index', 'Files', 0, '', '1', 1, 4, '商品 SKU 管理：分组内菜单，亦可由商品管理行内「SKU 管理」按 spuId 进入'
WHERE @sku_id IS NULL;

-- ---------- 3. 四项归位到分组 + 绝对路径 + 名称/图标/顺序 ----------
UPDATE mch_res SET parent_id = @grp_id, path = '/mall/category', sort = 1, icon = 'Grid',      name = '分类管理', visible = 1, status = '1', update_time = NOW() WHERE deleted = 0 AND component = 'mall/category/index';
UPDATE mch_res SET parent_id = @grp_id, path = '/mall/specDef',  sort = 2, icon = 'Operation', name = '规格管理', visible = 1, status = '1', update_time = NOW() WHERE deleted = 0 AND component = 'mall/specDef/index';
UPDATE mch_res SET parent_id = @grp_id, path = '/mall/spu',      sort = 3, icon = 'Goods',     name = '商品管理', visible = 1, status = '1', update_time = NOW() WHERE deleted = 0 AND component = 'mall/spu/index';
UPDATE mch_res SET parent_id = @grp_id, path = '/mall/sku',      sort = 4, icon = 'Files',     name = 'SKU 管理', visible = 1, status = '1', update_time = NOW() WHERE deleted = 0 AND component = 'mall/sku/index';

-- ---------- 4. 分组定名与排序（临时名改回「商品管理」，置于根下第一位） ----------
UPDATE mch_res SET parent_id = @mall_root, type = 2, path = '/mall/product', component = 'Layout', name = '商品管理', icon = 'ShoppingBag', sort = 1, visible = 1, status = '1', update_time = NOW()
WHERE deleted = 0 AND id = @grp_id;

-- ---------- 5. 其余根下子节点顺延 2..N，消除 sort 冲突 ----------
SET @n := 1;
UPDATE mch_res
SET sort = (@n := @n + 1), update_time = NOW()
WHERE deleted = 0
  AND parent_id = @mall_root
  AND id <> @grp_id
ORDER BY sort, id;

COMMIT;