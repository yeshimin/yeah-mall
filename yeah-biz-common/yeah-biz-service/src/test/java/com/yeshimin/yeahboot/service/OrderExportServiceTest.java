package com.yeshimin.yeahboot.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.conditions.query.LambdaQueryChainWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.domain.dto.OrderExportQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderRefundEntity;
import com.yeshimin.yeahboot.data.repository.MerchantRepo;
import com.yeshimin.yeahboot.data.repository.OrderRefundRepo;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import com.yeshimin.yeahboot.data.repository.ShopRepo;
import com.yeshimin.yeahboot.data.mapper.OrderMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderExportServiceTest {

    @Mock private OrderRepo orderRepo;
    @Mock private OrderMapper orderMapper;
    @Mock private OrderRefundRepo refundRepo;
    @Mock private ShopRepo shopRepo;
    @Mock private MerchantRepo merchantRepo;
    @Mock(answer = Answers.RETURNS_SELF) private LambdaQueryChainWrapper<OrderRefundEntity> refundQuery;
    @InjectMocks private OrderExportService service;

    @Test
    void merchantScopeAndStableCursorAreMandatory() {
        OrderExportQueryDto query = new OrderExportQueryDto();
        assertThrows(BaseException.class, () -> service.buildWrapper(query, false));
        query.setMchId(7L);
        query.setShopId(8L);
        QueryWrapper<OrderEntity> wrapper = service.buildWrapper(query, false);
        wrapper.orderByAsc("create_time", "id");
        String sql = wrapper.getSqlSegment();
        assertTrue(sql.contains("mch_id"));
        assertTrue(sql.contains("shop_id"));
        assertTrue(sql.contains("ORDER BY create_time ASC,id ASC"));
        OrderExportService.applyCursor(wrapper, LocalDateTime.of(2026, 1, 1, 0, 0), 99L);
        assertTrue(wrapper.getSqlSegment().contains("create_time >"));
    }

    @Test
    void platformProjectionExcludesContactAndAddress() {
        OrderExportQueryDto query = new OrderExportQueryDto();
        String select = service.buildWrapper(query, true).getSqlSelect();
        assertTrue(select.contains("receiver_name"));
        assertFalse(select.contains("receiver_contact"));
        assertFalse(select.contains("receiver_full_address"));
        assertFalse(select.contains("receiver_detail_address"));
        assertEquals("张**", OrderExportService.maskName("张三"));
    }

    @Test
    void exportsDatabaseAmountSummaryInsteadOfPageTotals() throws Exception {
        OrderExportQueryDto query = new OrderExportQueryDto();
        query.setMchId(7L);
        query.setShopId(8L);
        Map<String, Object> summary = new HashMap<>();
        summary.put("orderCount", 3L);
        summary.put("finalAmount", new BigDecimal("100.00"));
        summary.put("payAmount", new BigDecimal("0.03"));
        summary.put("discountAmount", new BigDecimal("20.00"));
        summary.put("refundAmount", new BigDecimal("10.00"));
        when(orderRepo.exportSummary(any())).thenReturn(summary);
        when(orderRepo.page(any(Page.class), any(QueryWrapper.class))).thenReturn(new Page<OrderEntity>(1, 500, 0));
        MockHttpServletResponse response = new MockHttpServletResponse();

        service.export(response, query, false);

        String csv = new String(response.getContentAsByteArray(), StandardCharsets.UTF_8);
        assertTrue(csv.contains("3,100.00,0.03,20.00,10.00"));
        assertEquals("text/csv;charset=UTF-8", response.getContentType());
        assertTrue(response.getHeader("Content-Disposition").contains("filename*=UTF-8''"));
    }

    @Test
    void refundSummaryAggregatesCorrelatedSubqueryForEveryOrder() {
        OrderRepo repo = new OrderRepo(orderMapper);
        QueryWrapper<OrderEntity> wrapper = new QueryWrapper<>();
        when(orderMapper.selectMaps(any(QueryWrapper.class))).thenReturn(java.util.Collections.singletonList(new HashMap<>()));

        repo.exportSummary(wrapper);

        assertTrue(wrapper.getSqlSelect().contains("SUM((SELECT SUM(COALESCE(r.real_refund_amount, r.refund_amount))"));
    }

    @Test
    void batchSizeDoesNotExceedGlobalPageLimit() {
        assertEquals(500, OrderExportService.EXPORT_BATCH_SIZE);
    }
}
