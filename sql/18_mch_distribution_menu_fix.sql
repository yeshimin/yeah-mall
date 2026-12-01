-- 分销菜单修复增量：已经执行过 17_mch_distribution_increment.sql 的环境执行本文件即可。
-- 修复内容：
-- 1. 商家“分销管理”从二级菜单修正为一级分组（type=1, parent_id=0），否则前端不渲染；
-- 2. “打款记录”图标 Wallet 替换为系统已有的 Money；
-- 3. 同时兜底修正平台/商家分销菜单的启用、可见状态。
-- 执行后请退出商家后台重新登录，或整页强制刷新，菜单有登录态缓存。

START TRANSACTION;

-- 商家一级分组：分销管理
UPDATE mch_res
SET type = 1,
    parent_id = 0,
    icon = 'Connection',
    status = '1',
    visible = 1,
    deleted = 0
WHERE component = 'Layout'
  AND path = '/mall/distribution';

-- 商家“打款记录”图标
UPDATE mch_res
SET icon = 'Money',
    status = '1',
    visible = 1,
    deleted = 0
WHERE component = 'mall/mch-distribution/payouts/index';

-- 商家其余分销子菜单兜底启用
UPDATE mch_res
SET status = '1',
    visible = 1,
    deleted = 0
WHERE component IN (
    'mall/mch-distribution/settings/index',
    'mall/mch-distribution/promoters/index',
    'mall/mch-distribution/product-rates/index',
    'mall/mch-distribution/commissions/index'
);

-- 平台只读分销总览兜底启用
UPDATE sys_res
SET status = '1',
    visible = 1,
    deleted = 0
WHERE component = 'mall/distribution/index';

COMMIT;
