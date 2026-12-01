package com.yeshimin.yeahboot.data.common.consts;

/**
 * 统一库存流水常量。
 */
public final class InventoryConsts {

    private InventoryConsts() {
    }

    public static final String POOL_SOURCE = "SOURCE";
    public static final String POOL_SECKILL = "SECKILL";
    public static final String POOL_GROUP_BUY = "GROUP_BUY";
    public static final String POOL_POINTS = "POINTS";

    public static final String BIZ_ORDER_RESERVE = "ORDER_RESERVE";
    public static final String BIZ_ORDER_SHIP = "ORDER_SHIP";
    public static final String BIZ_ORDER_CANCEL = "ORDER_CANCEL";
    public static final String BIZ_REFUND_RESTOCK = "REFUND_RESTOCK";
    public static final String BIZ_PURCHASE_IN = "PURCHASE_IN";
    public static final String BIZ_OTHER_IN = "OTHER_IN";
    public static final String BIZ_DAMAGE_OUT = "DAMAGE_OUT";
    public static final String BIZ_OTHER_OUT = "OTHER_OUT";
    public static final String BIZ_MANUAL_ADJUST = "MANUAL_ADJUST";
    public static final String BIZ_STOCKTAKE = "STOCKTAKE";
    public static final String BIZ_SKU_EDIT = "SKU_EDIT";
    public static final String BIZ_SKU_INIT = "SKU_INIT";
    public static final String BIZ_GROUP_RESERVE = "GROUP_RESERVE";
    public static final String BIZ_GROUP_RELEASE = "GROUP_RELEASE";
    public static final String BIZ_POINTS_EXCHANGE = "POINTS_EXCHANGE";
    public static final String BIZ_POINTS_CANCEL = "POINTS_CANCEL";

    public static final String OPERATOR_SYSTEM = "SYSTEM";
    public static final String OPERATOR_MERCHANT = "MERCHANT";
    public static final String OPERATOR_PLATFORM = "PLATFORM";

    public static final String STATUS_NORMAL = "normal";
    public static final String STATUS_WARNING = "warning";
    public static final String STATUS_OUT = "out";

    public static final int DEFAULT_WARNING_THRESHOLD = 10;
}
