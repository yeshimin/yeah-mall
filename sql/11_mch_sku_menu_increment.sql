-- 商家 SKU 管理菜单增量：请人工确认后执行，程序不会自动执行。
-- 执行顺序：在 04_menu_order_and_icon.sql 之后。
-- 背景：SKU 管理页（mall/sku/index）此前仅由商品管理(SPU)行内「更多 → SKU 管理」深链进入，
--       无独立菜单节点。按定稿菜单规划（平级、不建分组），将其补为商城管理根下的平级菜单，
--       与 分类管理 / 规格管理 / 商品管理 同级，置于商品管理之后。
-- 商家菜单（mch_res）无角色资源关联表，visible=1 且 status='1' 即对商家主体可见（参照 08 增量先例）。

START TRANSACTION;

SET @sku_seed_id := CAST(
    (UNIX_TIMESTAMP(CURRENT_TIMESTAMP(3)) * 1000 - 1288834974657) * 4194304 + 3300 AS UNSIGNED
);

-- 商城管理根菜单（mch_res 中 component=Layout、path=/mall 的顶级节点，种子 id=1）。
SET @mall_parent_id := (
    SELECT id
    FROM mch_res
    WHERE deleted = 0
      AND component = 'Layout'
      AND path = '/mall'
    LIMIT 1
);

SET @sku_res_id := (
    SELECT id
    FROM mch_res
    WHERE deleted = 0
      AND component = 'mall/sku/index'
    LIMIT 1
);

-- 为 SKU 腾出 sort=4（商品管理 sort=3 之后）：仅当 SKU 尚不存在时，把同级 sort>=4 的节点整体后移一位。
UPDATE mch_res
SET sort = sort + 1,
    update_time = NOW()
WHERE deleted = 0
  AND parent_id = COALESCE(@mall_parent_id, 1)
  AND sort >= 4
  AND component <> 'mall/sku/index'
  AND @sku_res_id IS NULL;

INSERT INTO mch_res
    (id, type, parent_id, name, permission, path, component, icon,
     is_link, link_url, status, visible, sort, remark)
SELECT @sku_seed_id + 1, 2, COALESCE(@mall_parent_id, 1), 'SKU 管理', '', 'sku', 'mall/sku/index', 'Files',
       0, '', '1', 1, 4, '商品 SKU 管理：可独立菜单访问，也可由商品管理行内「SKU 管理」按 spuId 进入'
WHERE @sku_res_id IS NULL;

COMMIT;