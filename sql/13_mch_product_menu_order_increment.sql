-- 【已被 14_mch_product_group_increment.sql 取代，请勿再执行本脚本】
-- 本脚本按旧定稿「四项平级、不建分组」调顺序；现定稿恢复「商品管理」父分组，执行 14 即可（14 幂等，可覆盖本脚本结果）。
-- 商家「商品」四项菜单顺序增量（只调顺序，不动其它业务）。
-- 适用：已执行过 00 种子 / 03 / 04 / 11 / 12 任意旧版本之后，直接重复执行本脚本即可，幂等。
-- 目标结构（商城管理根下，与原型 merchantSections 一致）：
--   1 分类管理 / 2 规格管理 / 3 商品管理 / 4 SKU 管理（四项平级，无「商品管理」分组）
--   5+ 其余根下节点（交易服务/优惠券管理/秒杀管理/拼团管理/店铺管理/资金结算等）保持现有相对顺序顺延。
-- 说明：
--   1) 四项按 component 定位并强制 parent_id=商城管理根，兼容旧版把叶子挂到别处的情况。
--   2) SKU 节点存在性兜底：只跑过 04 的库可能没有 SKU 菜单，这里补一个平级节点。
--   3) 旧版增量可能留下 sort<=4 的兄弟节点（如 Banner=4），与四项的 1-4 冲突导致顺序不确定；
--      末尾把「除四项外」的根下子节点按现有 sort,id 相对顺序重排为 5..N，消除冲突且可重复执行。
--   4) 执行后请退出并重新登录，刷新动态菜单。

START TRANSACTION;

-- 商城管理根菜单（component=Layout、path=/mall 的顶级节点，种子 id=1）。
SET @mall_root := (SELECT id FROM mch_res WHERE deleted = 0 AND component = 'Layout' AND path = '/mall' LIMIT 1);

-- ---------- 1. SKU 平级节点兜底 ----------
SET @sku_id := (SELECT id FROM mch_res WHERE deleted = 0 AND component = 'mall/sku/index' LIMIT 1);
INSERT INTO mch_res (type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT 2, @mall_root, 'SKU 管理', '', 'sku', 'mall/sku/index', 'Files', 0, '', '1', 1, 4, '商品 SKU 管理：平级菜单，亦可由商品管理行内「SKU 管理」按 spuId 进入'
WHERE @sku_id IS NULL;

-- ---------- 2. 四项归位 + 名称/图标/绝对顺序 ----------
UPDATE mch_res SET parent_id = @mall_root, sort = 1, icon = 'Grid',      name = '分类管理', visible = 1, status = '1', update_time = NOW() WHERE deleted = 0 AND component = 'mall/category/index';
UPDATE mch_res SET parent_id = @mall_root, sort = 2, icon = 'Operation', name = '规格管理', visible = 1, status = '1', update_time = NOW() WHERE deleted = 0 AND component = 'mall/specDef/index';
UPDATE mch_res SET parent_id = @mall_root, sort = 3, icon = 'Goods',     name = '商品管理', visible = 1, status = '1', update_time = NOW() WHERE deleted = 0 AND component = 'mall/spu/index';
UPDATE mch_res SET parent_id = @mall_root, sort = 4, icon = 'Files',     name = 'SKU 管理', visible = 1, status = '1', update_time = NOW() WHERE deleted = 0 AND component = 'mall/sku/index';

-- ---------- 3. 其余根下子节点顺延 5..N，消除 sort 冲突 ----------
SET @n := 4;
UPDATE mch_res
SET sort = (@n := @n + 1), update_time = NOW()
WHERE deleted = 0
  AND parent_id = @mall_root
  AND component NOT IN ('mall/category/index', 'mall/specDef/index', 'mall/spu/index', 'mall/sku/index')
ORDER BY sort, id;

COMMIT;