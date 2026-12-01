package com.yeshimin.yeahboot.app.service;

import com.yeshimin.yeahboot.data.domain.dto.ProductSpuSearchQuery;
import org.apache.ibatis.builder.xml.XMLMapperBuilder;
import org.apache.ibatis.io.Resources;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductSpuMapperSqlTest {

    private static Configuration configuration;

    @BeforeAll
    static void parseMapper() throws Exception {
        configuration = new Configuration();
        String resource = "mapper/ProductSpuMapper.xml";
        try (InputStream inputStream = Resources.getResourceAsStream(resource)) {
            new XMLMapperBuilder(inputStream, configuration, resource, configuration.getSqlFragments()).parse();
        }
    }

    @Test
    void skuAndSpecMatchesUseExistsWithoutDuplicatingSpu() {
        String sql = this.normalizedSql();

        assertTrue(sql.contains("select spu.* from s_product_spu spu"));
        assertTrue(sql.contains("spu.name like"));
        assertTrue(sql.contains("spu.subtitle like"));
        assertTrue(sql.contains("exists ( select 1 from s_product_sku sku"));
        assertTrue(sql.contains("sku.name like"));
        assertTrue(sql.contains("from s_product_sku_spec sku_spec"));
        assertTrue(sql.contains("spec_opt.opt_name like"));
        assertFalse(sql.contains("from s_product_sku sku join"));
    }

    @Test
    void priceAndScopeFiltersPrecedeOrderAndPagination() {
        String sql = this.normalizedSql();

        assertTrue(sql.contains("spu.is_enabled = 1"));
        assertTrue(sql.contains("spu.shop_id in"));
        assertTrue(sql.contains("spu.max_price >= ?"));
        assertTrue(sql.contains("spu.min_price <= ?"));
        assertTrue(sql.indexOf("spu.max_price") < sql.indexOf("order by"));
        assertTrue(sql.indexOf("spu.min_price") < sql.indexOf("order by"));
        assertFalse(sql.contains("limit"));
    }

    private String normalizedSql() {
        ProductSpuSearchQuery query = new ProductSpuSearchQuery();
        query.setKeyword("yellow");
        query.setCategoryId(8L);
        query.setMinPrice(new BigDecimal("10.00"));
        query.setMaxPrice(new BigDecimal("30.00"));
        query.setSortBy("4");
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("shopIds", Collections.singletonList(1L));
        parameters.put("query", query);

        MappedStatement statement = configuration.getMappedStatement(
                "com.yeshimin.yeahboot.data.mapper.ProductSpuMapper.selectAppProductPage");
        BoundSql boundSql = statement.getBoundSql(parameters);
        return boundSql.getSql().replaceAll("\\s+", " ").trim().toLowerCase();
    }
}
