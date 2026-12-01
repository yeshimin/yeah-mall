package com.yeshimin.yeahboot.app.service;

import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderMapperSqlTest {

    private static Configuration configuration;

    @BeforeAll
    static void parseMapper() throws Exception {
        configuration = new Configuration();
        String resource = "mapper/OrderMapper.xml";
        try (InputStream inputStream = Resources.getResourceAsStream(resource)) {
            new XMLMapperBuilder(inputStream, configuration, resource, configuration.getSqlFragments()).parse();
        }
    }

    @Test
    void growthCandidatesExcludeLedgerOrdersAndUseDueEligibilityFilters() {
        String sql = this.normalizedSql(false);

        assertTrue(sql.contains("o.receive_time <= ?"));
        assertTrue(sql.contains("o.final_amount >= 1"));
        assertTrue(sql.contains("o.status = ? and o.refund_status = ?"));
        assertTrue(sql.contains("or (o.status = ? and o.refund_status = ?)"));
        assertTrue(sql.contains("not exists ( select 1 from s_member_growth_ledger g"));
        assertTrue(sql.contains("g.biz_type = ? and g.biz_id = o.id"));
        assertTrue(sql.contains("order by o.receive_time asc, o.id asc limit ?"));
        assertFalse(sql.contains("offset"));
    }

    @Test
    void growthCandidatesUseKeysetCursorInsteadOfOffset() {
        String firstPage = this.normalizedSql(false);
        String nextPage = this.normalizedSql(true);

        assertFalse(firstPage.contains("o.receive_time > ?"));
        assertTrue(nextPage.contains("o.receive_time > ?"));
        assertTrue(nextPage.contains("o.receive_time = ? and o.id > ?"));
        assertFalse(nextPage.contains("offset"));
    }

    private String normalizedSql(boolean withCursor) {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("releaseBefore", LocalDateTime.of(2026, 11, 23, 2, 30));
        parameters.put("afterReceiveTime", withCursor ? LocalDateTime.of(2026, 11, 20, 10, 0) : null);
        parameters.put("afterId", withCursor ? 100L : null);
        parameters.put("limit", 200);
        parameters.put("completedStatus", "4");
        parameters.put("refundStatus", "6");
        parameters.put("noRefundStatus", "0");
        parameters.put("rejectedRefundStatus", "4");
        parameters.put("growthBizType", "ORDER_COMPLETE");

        MappedStatement statement = configuration.getMappedStatement(
                "com.yeshimin.yeahboot.data.mapper.OrderMapper.selectGrowthReleaseCandidates");
        BoundSql boundSql = statement.getBoundSql(parameters);
        return boundSql.getSql().replaceAll("\\s+", " ").trim().toLowerCase();
    }
}
