package com.yeshimin.yeahboot.app.service;

import com.yeshimin.yeahboot.app.domain.dto.ProductSpuQueryDto;
import org.junit.jupiter.api.Test;

import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;
import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductSpuQueryDtoTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsBackedPriceRangeFilters() {
        ProductSpuQueryDto query = this.validQuery();
        query.setMinPrice(new BigDecimal("10.00"));
        query.setMaxPrice(new BigDecimal("99.90"));

        Set<ConstraintViolation<ProductSpuQueryDto>> violations = validator.validate(query);

        assertTrue(violations.isEmpty());
    }

    @Test
    void rejectsNegativePriceFilters() {
        ProductSpuQueryDto query = this.validQuery();
        query.setMinPrice(new BigDecimal("-0.01"));

        Set<ConstraintViolation<ProductSpuQueryDto>> violations = validator.validate(query);

        assertEquals(1, violations.size());
        assertTrue(violations.iterator().next().getMessage().contains("不能小于0"));
    }

    private ProductSpuQueryDto validQuery() {
        ProductSpuQueryDto query = new ProductSpuQueryDto();
        query.setKeyword(" shoes ");
        query.setSortBy("1");
        query.setPageSize(20);
        return query;
    }
}
