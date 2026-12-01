-- 历史订单快照兼容：已有订单、评价与佣金仍直接引用原文件 Key。
-- 将这些已存在的存储记录标记为长期使用，避免商品换图或头像更换后被清理任务删除。

UPDATE sys_storage s
JOIN (
    SELECT spu_main_image AS file_key FROM s_order_item WHERE spu_main_image <> ''
    UNION
    SELECT member_avatar AS file_key FROM s_order WHERE member_avatar <> ''
    UNION
    SELECT product_image AS file_key FROM s_points_order WHERE product_image <> ''
    UNION
    SELECT spu_main_image AS file_key FROM s_product_sku_review WHERE spu_main_image <> ''
    UNION
    SELECT spu_main_image AS file_key FROM s_mch_distribution_commission WHERE spu_main_image <> ''
) r ON r.file_key = s.file_key
SET s.deleted = 0,
    s.is_used = 1,
    s.cleanable_time = '2099-12-31 23:59:59';
