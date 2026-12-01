-- 商家菜单与原型 merchantSections 严格对齐增量：请人工确认后执行，程序不会自动执行。
-- 执行顺序：在 00 种子、03_review_increment.sql、04_menu_order_and_icon.sql 之后；
--           与 11_mch_sku_menu_increment.sql 互补（本脚本自带 SKU 节点兜底，可独立达成菜单对齐）。
-- 目标结构（商城管理根下）：
--   分类管理 / 规格管理 / 商品管理 / SKU 管理（本脚本写作四项平级；现定稿已恢复「商品管理」父分组，
--   执行本脚本后请再执行 14_mch_product_group_increment.sql 将四项归入分组，14 幂等可重复）
--   交易服务（订单管理 / 评价管理 / 客服消息）
--   优惠券管理（优惠券 / 领取记录 / 使用记录）
--   秒杀管理（活动列表 / 报名记录 / 秒杀商品）
--   拼团管理（活动列表 / 申请记录 / 拼团商品 / 拼团订单）
--   店铺管理（轮播图 / 物流设置 / 店铺设置）
--   资金结算（结算管理）
-- 说明：
--   1) 分组节点沿用种子既有写法 type=2、component=Layout（参照秒杀管理 id=10），前端渲染为 el-sub-menu。
--   2) 新建分组（交易服务/店铺管理/资金结算）仅作菜单容器；其下叶子改用绝对路径 /mall/*，
--      保留既有页面路由不变（前端 buildDynamicRouteNode 对绝对子路径原样保留）。
--   3) 商家无角色资源关联表，visible=1 且 status='1' 即对商家主体可见（参照 08 增量先例）。
--   4) 全部语句按 component/path 定位并带存在性兜底，可重复执行；执行后请退出并重新登录刷新动态菜单。

START TRANSACTION;

-- 商城管理根菜单（component=Layout、path=/mall 的顶级节点，种子 id=1）。
SET @mall_root := (SELECT id FROM mch_res WHERE deleted = 0 AND component = 'Layout' AND path = '/mall' LIMIT 1);

-- ---------- 1. 新建三个分组容器（存在则跳过） ----------
SET @trade_id := (SELECT id FROM mch_res WHERE deleted = 0 AND component = 'Layout' AND path = '/mall/trade' LIMIT 1);
INSERT INTO mch_res (type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT 2, @mall_root, '交易服务', '', '/mall/trade', 'Layout', 'Tickets', 0, '', '1', 1, 5, '交易服务分组：订单管理/评价管理/客服消息'
WHERE @trade_id IS NULL;
SET @trade_id := (SELECT id FROM mch_res WHERE deleted = 0 AND component = 'Layout' AND path = '/mall/trade' LIMIT 1);

SET @shop_id := (SELECT id FROM mch_res WHERE deleted = 0 AND component = 'Layout' AND path = '/mall/shop-manage' LIMIT 1);
INSERT INTO mch_res (type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT 2, @mall_root, '店铺管理', '', '/mall/shop-manage', 'Layout', 'Shop', 0, '', '1', 1, 9, '店铺管理分组：轮播图/物流设置/店铺设置'
WHERE @shop_id IS NULL;
SET @shop_id := (SELECT id FROM mch_res WHERE deleted = 0 AND component = 'Layout' AND path = '/mall/shop-manage' LIMIT 1);

SET @fund_id := (SELECT id FROM mch_res WHERE deleted = 0 AND component = 'Layout' AND path = '/mall/fund' LIMIT 1);
INSERT INTO mch_res (type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT 2, @mall_root, '资金结算', '', '/mall/fund', 'Layout', 'Money', 0, '', '1', 1, 10, '资金结算分组：结算管理'
WHERE @fund_id IS NULL;
SET @fund_id := (SELECT id FROM mch_res WHERE deleted = 0 AND component = 'Layout' AND path = '/mall/fund' LIMIT 1);

-- ---------- 2. 叶子节点存在性兜底（SKU / 评价管理 / 结算管理） ----------
SET @sku_id := (SELECT id FROM mch_res WHERE deleted = 0 AND component = 'mall/sku/index' LIMIT 1);
INSERT INTO mch_res (type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT 2, @mall_root, 'SKU 管理', '', 'sku', 'mall/sku/index', 'Files', 0, '', '1', 1, 4, '商品 SKU 管理：可独立菜单访问，也可由商品管理行内「SKU 管理」按 spuId 进入'
WHERE @sku_id IS NULL;

SET @review_id := (SELECT id FROM mch_res WHERE deleted = 0 AND component = 'mall/mch-review/index' LIMIT 1);
INSERT INTO mch_res (type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT 2, @trade_id, '评价管理', '', '/mall/review', 'mall/mch-review/index', 'ChatDotRound', 0, '', '1', 1, 2, '商家商品评价管理'
WHERE @review_id IS NULL;

SET @settle_id := (SELECT id FROM mch_res WHERE deleted = 0 AND component = 'mall/mch-settlement/index' LIMIT 1);
INSERT INTO mch_res (type, parent_id, name, permission, path, component, icon, is_link, link_url, status, visible, sort, remark)
SELECT 2, @fund_id, '结算管理', '', '/mall/mch-settlement', 'mall/mch-settlement/index', 'Money', 0, '', '1', 1, 1, '商家资金结算管理'
WHERE @settle_id IS NULL;

-- ---------- 3. 商品四项平级（顺序/图标/名称） ----------
UPDATE mch_res SET sort = 1, icon = 'Grid',      name = '分类管理', update_time = NOW() WHERE deleted = 0 AND component = 'mall/category/index';
UPDATE mch_res SET sort = 2, icon = 'Operation', name = '规格管理', update_time = NOW() WHERE deleted = 0 AND component = 'mall/specDef/index';
UPDATE mch_res SET sort = 3, icon = 'Goods',     name = '商品管理', update_time = NOW() WHERE deleted = 0 AND component = 'mall/spu/index';
UPDATE mch_res SET sort = 4, icon = 'Files',     name = 'SKU 管理', update_time = NOW() WHERE deleted = 0 AND component = 'mall/sku/index';

-- ---------- 4. 交易服务分组：订单/评价/客服（绝对路径保留 /mall/* 路由） ----------
UPDATE mch_res SET parent_id = @trade_id, path = '/mall/order',  name = '订单管理', icon = 'Tickets',      sort = 1, update_time = NOW() WHERE deleted = 0 AND component = 'mall/order/index';
UPDATE mch_res SET parent_id = @trade_id, path = '/mall/review', name = '评价管理', icon = 'ChatDotRound', sort = 2, update_time = NOW() WHERE deleted = 0 AND component = 'mall/mch-review/index';
UPDATE mch_res SET parent_id = @trade_id, path = '/mall/cschat', name = '客服消息', icon = 'ChatDotRound', sort = 3, update_time = NOW() WHERE deleted = 0 AND component = 'mall/cschat/index';

-- ---------- 5. 店铺管理分组：轮播图/物流设置/店铺设置（重命名 + 绝对路径） ----------
UPDATE mch_res SET parent_id = @shop_id, path = '/mall/banner',   name = '轮播图',   icon = 'Picture', sort = 1, update_time = NOW() WHERE deleted = 0 AND component = 'mall/banner/index';
UPDATE mch_res SET parent_id = @shop_id, path = '/mall/shipping', name = '物流设置', icon = 'Van',     sort = 2, update_time = NOW() WHERE deleted = 0 AND component = 'mall/shipping/index';
UPDATE mch_res SET parent_id = @shop_id, path = '/mall/settings', name = '店铺设置', icon = 'Setting', sort = 3, update_time = NOW() WHERE deleted = 0 AND component = 'mall/settings/index';

-- ---------- 6. 资金结算分组：结算管理 ----------
UPDATE mch_res SET parent_id = @fund_id, path = '/mall/mch-settlement', name = '结算管理', icon = 'Money', sort = 1, update_time = NOW() WHERE deleted = 0 AND component = 'mall/mch-settlement/index';

-- ---------- 7. 优惠券管理分组（sort=6）：优惠券/领取记录/使用记录 ----------
UPDATE mch_res SET sort = 6, icon = 'Ticket', name = '优惠券管理', update_time = NOW() WHERE deleted = 0 AND component = 'Layout' AND path = '/mch-coupon';
UPDATE mch_res SET name = '优惠券',   icon = 'Ticket',     sort = 1, update_time = NOW() WHERE deleted = 0 AND component = 'mall/mch-coupon/list/index';
UPDATE mch_res SET name = '领取记录', icon = 'Collection', sort = 2, update_time = NOW() WHERE deleted = 0 AND component = 'mall/mch-coupon/receive/index';
UPDATE mch_res SET name = '使用记录', icon = 'Document',   sort = 3, update_time = NOW() WHERE deleted = 0 AND component = 'mall/mch-coupon/record/index';

-- ---------- 8. 秒杀管理分组（sort=7）：活动列表/报名记录/秒杀商品 ----------
UPDATE mch_res SET sort = 7, icon = 'Lightning', name = '秒杀管理', update_time = NOW() WHERE deleted = 0 AND component = 'Layout' AND path = '/mch-seckill';
UPDATE mch_res SET name = '活动列表', icon = 'Calendar',        sort = 1, update_time = NOW() WHERE deleted = 0 AND component = 'mall/mch-seckill/activity/index';
UPDATE mch_res SET name = '报名记录', icon = 'DocumentChecked', sort = 2, update_time = NOW() WHERE deleted = 0 AND component = 'mall/mch-seckill/apply/index';
UPDATE mch_res SET name = '秒杀商品', icon = 'Goods',           sort = 3, update_time = NOW() WHERE deleted = 0 AND component = 'mall/mch-seckill/product/index';

-- ---------- 9. 拼团管理分组（sort=8）：活动列表/申请记录/拼团商品/拼团订单 ----------
UPDATE mch_res SET sort = 8, icon = 'Connection', name = '拼团管理', update_time = NOW() WHERE deleted = 0 AND component = 'Layout' AND path = '/mch-group-buy';
UPDATE mch_res SET name = '活动列表', icon = 'Calendar',        sort = 1, update_time = NOW() WHERE deleted = 0 AND component = 'mall/mch-group-buy/activity/index';
UPDATE mch_res SET name = '申请记录', icon = 'DocumentChecked', sort = 2, update_time = NOW() WHERE deleted = 0 AND component = 'mall/mch-group-buy/apply/index';
UPDATE mch_res SET name = '拼团商品', icon = 'Goods',           sort = 3, update_time = NOW() WHERE deleted = 0 AND component = 'mall/mch-group-buy/product/index';
UPDATE mch_res SET name = '拼团订单', icon = 'Tickets',         sort = 4, update_time = NOW() WHERE deleted = 0 AND component = 'mall/mch-group-buy/order/index';

-- ---------- 10. 商城管理根图标 ----------
UPDATE mch_res SET name = '商城管理', icon = 'ShoppingBag', sort = 1, update_time = NOW() WHERE deleted = 0 AND component = 'Layout' AND path = '/mall';

COMMIT;