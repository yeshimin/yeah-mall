package com.yeshimin.yeahboot.merchant.domain.dto;

import com.yeshimin.yeahboot.common.controller.validation.Update;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;
import javax.validation.ValidatorFactory;
import java.util.Collections;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductSpuUpdateDtoTest {

    private static ValidatorFactory validatorFactory;
    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @Test
    void acceptsNullOptionalFields() {
        Set<ConstraintViolation<ProductSpuUpdateDto>> violations = validator.validate(baseDto(), Update.class);

        assertTrue(violations.isEmpty(), violations::toString);
    }

    @Test
    void acceptsExplicitEmptyMediaAndCollections() {
        ProductSpuUpdateDto dto = baseDto();
        dto.setName("");
        dto.setSubtitle("");
        dto.setDetailDesc("");
        dto.setSpecs(Collections.emptyList());
        dto.setDetailImages(Collections.emptyList());
        dto.setVideoFileKey("");
        dto.setVideoCoverFileKey("");

        Set<ConstraintViolation<ProductSpuUpdateDto>> violations = validator.validate(dto, Update.class);

        assertTrue(violations.isEmpty(), violations::toString);
    }

    @Test
    void leavesBusinessRuleValidationToService() {
        ProductSpuUpdateDto dto = baseDto();
        dto.setCategoryId(0L);
        dto.setSubtitle(String.join("", Collections.nCopies(129, "字")));

        Set<ConstraintViolation<ProductSpuUpdateDto>> violations = validator.validate(dto, Update.class);

        assertTrue(violations.isEmpty(), violations::toString);
    }

    @Test
    void requiresIdForUpdate() {
        ProductSpuUpdateDto dto = baseDto();
        dto.setId(null);

        Set<ConstraintViolation<ProductSpuUpdateDto>> violations = validator.validate(dto, Update.class);

        assertEquals(1, violations.size());
        assertEquals("id", violations.iterator().next().getPropertyPath().toString());
    }

    private ProductSpuUpdateDto baseDto() {
        ProductSpuUpdateDto dto = new ProductSpuUpdateDto();
        dto.setId(10L);
        return dto;
    }
}
