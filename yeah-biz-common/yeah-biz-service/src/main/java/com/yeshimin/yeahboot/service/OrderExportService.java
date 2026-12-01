package com.yeshimin.yeahboot.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.common.enums.AfterSaleStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.OrderStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.OrderTypeEnum;
import com.yeshimin.yeahboot.data.common.enums.RefundTypeEnum;
import com.yeshimin.yeahboot.data.common.enums.RefundStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.WxRefundStatusEnum;
import com.yeshimin.yeahboot.data.domain.dto.OrderExportQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.MerchantEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderRefundEntity;
import com.yeshimin.yeahboot.data.domain.entity.ShopEntity;
import com.yeshimin.yeahboot.data.repository.MerchantRepo;
import com.yeshimin.yeahboot.data.repository.OrderRefundRepo;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import com.yeshimin.yeahboot.data.repository.ShopRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 订单对账导出，游标分批且数据库汇总。 */
@Service
@RequiredArgsConstructor
public class OrderExportService {

    public static final int EXPORT_BATCH_SIZE = MallCsvWriter.maxBatchSize();
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final OrderRepo orderRepo;
    private final OrderRefundRepo refundRepo;
    private final ShopRepo shopRepo;
    private final MerchantRepo merchantRepo;

    public IPage<OrderEntity> page(OrderExportQueryDto query, Page<OrderEntity> page) {
        QueryWrapper<OrderEntity> wrapper = buildWrapper(query, true);
        wrapper.orderByDesc("create_time", "id");
        IPage<OrderEntity> result = orderRepo.page(page, wrapper);
        enrichNames(result.getRecords(), true);
        for (OrderEntity order : result.getRecords()) {
            order.setReceiverName(maskName(order.getReceiverName()));
        }
        return result;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ, rollbackFor = Exception.class)
    public void export(HttpServletResponse response, OrderExportQueryDto query, boolean platform) throws IOException {
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", MallCsvWriter.contentDisposition("orders-" + System.currentTimeMillis() + ".csv"));
        QueryWrapper<OrderEntity> filters = buildFilters(query, platform);
        Map<String, Object> summary = orderRepo.exportSummary(filters);
        try (MallCsvWriter csv = new MallCsvWriter(response.getOutputStream())) {
            csv.writeRow("订单数", "商品成交金额(finalAmount)", "资金实付(payAmount)", "优惠金额", "成功退款额");
            csv.writeRow(number(summary.get("orderCount")), number(summary.get("finalAmount")),
                    number(summary.get("payAmount")), number(summary.get("discountAmount")),
                    number(summary.get("refundAmount")));
            csv.writeRow();
            csv.writeRow(platform
                    ? new String[]{"订单号", "商家ID", "商家名称", "店铺ID", "店铺名称", "订单类型", "订单状态", "退款状态",
                    "售后类型", "售后进度", "商品总额(totalAmount)", "商品成交金额(finalAmount)", "优惠金额", "资金实付(payAmount)",
                    "成功退款额", "收货人姓名(脱敏)", "创建时间", "支付时间"}
                    : new String[]{"订单号", "商家ID", "店铺ID", "店铺名称", "订单类型", "订单状态", "退款状态",
                    "售后类型", "售后进度", "商品总额(totalAmount)", "商品成交金额(finalAmount)", "优惠金额", "资金实付(payAmount)",
                    "成功退款额", "收货人姓名", "收货人联系方式", "收货地址", "创建时间", "支付时间"});
            LocalDateTime cursorTime = null;
            Long cursorId = null;
            while (true) {
                QueryWrapper<OrderEntity> wrapper = buildWrapper(query, platform);
                wrapper.orderByAsc("create_time", "id");
                applyCursor(wrapper, cursorTime, cursorId);
                List<OrderEntity> records = orderRepo.page(new Page<OrderEntity>(1, EXPORT_BATCH_SIZE), wrapper).getRecords();
                if (records.isEmpty()) {
                    break;
                }
                enrichNames(records, platform);
                Map<Long, BigDecimal> refunds = successfulRefunds(records);
                for (OrderEntity order : records) {
                    if (platform) {
                        csv.writeRow(order.getOrderNo(), order.getMchId(), order.getMerchantName(), order.getShopId(),
                                order.getShopName(), orderType(order.getOrderType()), orderStatus(order.getStatus()),
                                refundStatus(order.getRefundStatus()), refundType(order.getRefundType(), order.getRefundStatus()),
                                afterSaleStatus(order.getAfterSaleStatus()), order.getTotalAmount(), order.getFinalAmount(),
                                order.getDiscountAmount(), order.getPayAmount(), refunds.getOrDefault(order.getId(), BigDecimal.ZERO),
                                maskName(order.getReceiverName()), time(order.getCreateTime()), time(order.getPaySuccessTime()));
                    } else {
                        csv.writeRow(order.getOrderNo(), order.getMchId(), order.getShopId(), order.getShopName(),
                                orderType(order.getOrderType()), orderStatus(order.getStatus()), refundStatus(order.getRefundStatus()),
                                refundType(order.getRefundType(), order.getRefundStatus()), afterSaleStatus(order.getAfterSaleStatus()), order.getTotalAmount(),
                                order.getFinalAmount(), order.getDiscountAmount(), order.getPayAmount(),
                                refunds.getOrDefault(order.getId(), BigDecimal.ZERO), order.getReceiverName(),
                                order.getReceiverContact(), order.getReceiverFullAddress(), time(order.getCreateTime()), time(order.getPaySuccessTime()));
                    }
                }
                OrderEntity last = records.get(records.size() - 1);
                cursorTime = last.getCreateTime();
                cursorId = last.getId();
                csv.flush();
                if (records.size() < EXPORT_BATCH_SIZE) {
                    break;
                }
            }
            csv.flush();
        }
    }

    QueryWrapper<OrderEntity> buildWrapper(OrderExportQueryDto query, boolean platform) {
        QueryWrapper<OrderEntity> wrapper = buildFilters(query, platform);
        if (!platform) {
            wrapper.select("id", "create_time", "mch_id", "shop_id", "order_no", "status", "refund_status",
                    "order_type", "refund_type", "after_sale_status", "total_amount", "final_amount", "pay_amount",
                    "discount_amount", "receiver_name", "receiver_contact", "receiver_full_address", "pay_success_time");
        } else {
            wrapper.select("id", "create_time", "mch_id", "shop_id", "order_no", "status", "refund_status",
                    "order_type", "refund_type", "after_sale_status", "total_amount", "final_amount", "pay_amount",
                    "discount_amount", "receiver_name", "pay_success_time");
        }
        return wrapper;
    }

    private QueryWrapper<OrderEntity> buildFilters(OrderExportQueryDto query, boolean platform) {
        if (query == null || (!platform && (query.getMchId() == null || query.getShopId() == null))) {
            throw new BaseException("缺少订单导出权限范围");
        }
        QueryWrapper<OrderEntity> wrapper = new QueryWrapper<>();
        wrapper.eq(query.getMchId() != null, "mch_id", query.getMchId())
                .eq(query.getShopId() != null, "shop_id", query.getShopId())
                .eq(query.getId() != null, "id", query.getId())
                .like(StrUtil.isNotBlank(query.getOrderNo()), "order_no", StrUtil.trim(query.getOrderNo()))
                .eq(StrUtil.isNotBlank(query.getStatus()), "status", query.getStatus())
                .eq(StrUtil.isNotBlank(query.getRefundStatus()), "refund_status", query.getRefundStatus())
                .eq(query.getRefundType() != null, "refund_type", query.getRefundType())
                .ne(query.getRefundType() != null, "refund_status", RefundStatusEnum.NONE.getValue())
                .eq(StrUtil.isNotBlank(query.getAfterSaleStatus()), "after_sale_status", query.getAfterSaleStatus())
                .eq(query.getIsReviewed() != null, "is_reviewed", query.getIsReviewed())
                .eq(query.getOrderType() != null, "order_type", query.getOrderType())
                .ge(query.getCreateTimeStart() != null, "create_time", query.getCreateTimeStart())
                .le(query.getCreateTimeEnd() != null, "create_time", query.getCreateTimeEnd())
                .ge(query.getPaySuccessTimeStart() != null, "pay_success_time", query.getPaySuccessTimeStart())
                .le(query.getPaySuccessTimeEnd() != null, "pay_success_time", query.getPaySuccessTimeEnd());
        if (Boolean.TRUE.equals(query.getRefundPending())) {
            wrapper.eq("status", OrderStatusEnum.REFUND.getValue())
                    .in("refund_status", RefundStatusEnum.APPLYING.getValue(), RefundStatusEnum.PROCESSING.getValue());
        }
        return wrapper;
    }

    static <T> void applyCursor(QueryWrapper<T> wrapper, LocalDateTime time, Long id) {
        if (time == null || id == null) {
            return;
        }
        wrapper.and(value -> value.gt("create_time", time)
                .or().eq("create_time", time).gt("id", id));
    }

    private void enrichNames(List<OrderEntity> records, boolean platform) {
        Set<Long> shopIds = records.stream().map(OrderEntity::getShopId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, ShopEntity> shops = shopIds.isEmpty() ? Collections.emptyMap()
                : shopRepo.findListByIds(shopIds).stream().collect(Collectors.toMap(ShopEntity::getId, Function.identity(), (a, b) -> a));
        for (OrderEntity order : records) {
            ShopEntity shop = shops.get(order.getShopId());
            order.setShopName(shop == null ? "" : shop.getShopName());
        }
        if (!platform) {
            return;
        }
        Set<Long> merchantIds = records.stream().map(OrderEntity::getMchId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, MerchantEntity> merchants = merchantIds.isEmpty() ? Collections.emptyMap()
                : merchantRepo.findListByIds(merchantIds).stream().collect(Collectors.toMap(MerchantEntity::getId, Function.identity(), (a, b) -> a));
        for (OrderEntity order : records) {
            MerchantEntity merchant = merchants.get(order.getMchId());
            order.setMerchantName(merchant == null ? "" : merchant.getNickname());
        }
    }

    private Map<Long, BigDecimal> successfulRefunds(List<OrderEntity> records) {
        Set<Long> ids = records.stream().map(OrderEntity::getId).collect(Collectors.toSet());
        List<OrderRefundEntity> refunds = refundRepo.lambdaQuery().in(OrderRefundEntity::getOrderId, ids)
                .eq(OrderRefundEntity::getRefundStatus, WxRefundStatusEnum.SUCCESS.getValue()).list();
        Map<Long, BigDecimal> result = refunds.stream().collect(Collectors.groupingBy(OrderRefundEntity::getOrderId,
                Collectors.reducing(BigDecimal.ZERO, item -> item.getRealRefundAmount() == null
                        ? (item.getRefundAmount() == null ? BigDecimal.ZERO : item.getRefundAmount()) : item.getRealRefundAmount(), BigDecimal::add)));
        return result;
    }

    static String orderType(Integer value) {
        OrderTypeEnum type = value == null ? null : OrderTypeEnum.of(String.valueOf(value));
        return type == null ? (value == null ? "" : String.valueOf(value)) : type.getDesc();
    }

    static String orderStatus(String value) {
        OrderStatusEnum status = OrderStatusEnum.of(value);
        return status == null ? (value == null ? "" : value) : status.getDesc();
    }

    static String refundStatus(String value) {
        RefundStatusEnum status = RefundStatusEnum.of(value);
        return status == null ? (value == null ? "" : value) : status.getDesc();
    }

    static String refundType(Integer value, String refundStatus) {
        if (value == null || refundStatus == null || RefundStatusEnum.NONE.getValue().equals(refundStatus)) {
            return "无";
        }
        RefundTypeEnum type = RefundTypeEnum.of(String.valueOf(value));
        return type == null ? String.valueOf(value) : type.getDesc();
    }

    static String afterSaleStatus(String value) {
        for (AfterSaleStatusEnum status : AfterSaleStatusEnum.values()) {
            if (status.equalsValue(value)) {
                return status.getDesc();
            }
        }
        return value == null ? "" : value;
    }

    static String maskName(String name) {
        if (StrUtil.isBlank(name)) {
            return "";
        }
        int length = name.codePointCount(0, name.length());
        return length <= 1 ? "*" : new String(Character.toChars(name.codePointAt(0))) + "**";
    }

    static BigDecimal number(Object value) {
        return value == null ? BigDecimal.ZERO : new BigDecimal(value.toString());
    }

    static String time(LocalDateTime value) {
        return value == null ? "" : TIME.format(value);
    }
}
