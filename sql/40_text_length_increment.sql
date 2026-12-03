-- YeahMall 商城文本字段扩宽增量。
-- 只放宽用户可输入/可展示的字段，不修改订单号、状态、枚举和外部平台标识。
-- 可重复执行；执行前请备份数据库。

ALTER TABLE `s_member`
    MODIFY COLUMN `account` varchar(32) NOT NULL DEFAULT '' COMMENT '账号',
    MODIFY COLUMN `nickname` varchar(32) NOT NULL DEFAULT '' COMMENT '昵称';

ALTER TABLE `s_merchant`
    MODIFY COLUMN `nickname` varchar(32) NOT NULL DEFAULT '' COMMENT '昵称';

ALTER TABLE `s_shop`
    MODIFY COLUMN `shop_name` varchar(64) NOT NULL COMMENT '店铺名称';

ALTER TABLE `s_product_spu`
    MODIFY COLUMN `name` varchar(128) NOT NULL COMMENT '商品名称';

ALTER TABLE `s_product_category`
    MODIFY COLUMN `code` varchar(64) NOT NULL COMMENT '编码',
    MODIFY COLUMN `name` varchar(64) NOT NULL COMMENT '分类名称';

ALTER TABLE `s_seckill_spu`
    MODIFY COLUMN `name` varchar(128) NOT NULL COMMENT '商品名称';

ALTER TABLE `s_group_buy_spu`
    MODIFY COLUMN `name` varchar(128) NOT NULL COMMENT '商品名称';

ALTER TABLE `s_order_item`
    MODIFY COLUMN `spu_name` varchar(128) NOT NULL COMMENT 'SPU name（快照）',
    MODIFY COLUMN `sku_name` varchar(255) NOT NULL COMMENT 'SKU name（快照）';

ALTER TABLE `s_order`
    MODIFY COLUMN `member_nickname` varchar(32) NOT NULL DEFAULT '' COMMENT '会员昵称（快照）',
    MODIFY COLUMN `receiver_name` varchar(32) NOT NULL DEFAULT '' COMMENT '收货方姓名',
    MODIFY COLUMN `shipper_name` varchar(32) NOT NULL DEFAULT '' COMMENT '发货方姓名';

ALTER TABLE `s_member_address`
    MODIFY COLUMN `name` varchar(32) NOT NULL DEFAULT '' COMMENT '姓名';

ALTER TABLE `s_delivery_info`
    MODIFY COLUMN `name` varchar(32) NOT NULL DEFAULT '' COMMENT '姓名';

ALTER TABLE `s_product_sku_review`
    MODIFY COLUMN `spu_name` varchar(128) NOT NULL COMMENT 'SPU name',
    MODIFY COLUMN `nickname` varchar(32) NOT NULL DEFAULT '' COMMENT '买家昵称';