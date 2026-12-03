package com.yeshimin.yeahboot.service;

import com.yeshimin.yeahboot.data.domain.entity.FreightTemplateEntity;
import com.yeshimin.yeahboot.data.domain.entity.FreightTemplateRegionEntity;
import com.yeshimin.yeahboot.data.domain.entity.ProductSpuEntity;
import com.yeshimin.yeahboot.data.repository.FreightTemplateRegionRepo;
import com.yeshimin.yeahboot.data.repository.FreightTemplateRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpuRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FreightServiceTest {

    @Mock
    private FreightTemplateRepo templateRepo;
    @Mock
    private FreightTemplateRegionRepo regionRepo;
    @Mock
    private ProductSpuRepo productSpuRepo;
    @InjectMocks
    private FreightService service;

    private FreightTemplateEntity shopDefault;
    private FreightTemplateEntity spuTemplate;

    @BeforeEach
    void setUp() {
        shopDefault = template(1L, "默认", "10.00", "100.00");
        spuTemplate = template(2L, "特殊商品", "20.00", "0.00");
    }

    @Test
    void spuTemplateOverridesShopDefaultAndRegionFeeIsApplied() {
        ProductSpuEntity normal = new ProductSpuEntity();
        normal.setId(11L);
        ProductSpuEntity special = new ProductSpuEntity();
        special.setId(12L);
        special.setFreightTemplateId(2L);
        when(productSpuRepo.getOneById(11L)).thenReturn(normal);
        when(productSpuRepo.getOneById(12L)).thenReturn(special);
        when(templateRepo.findDefaultByShopId(9L)).thenReturn(shopDefault);
        when(templateRepo.findEnabledByIdAndShopId(2L, 9L)).thenReturn(spuTemplate);

        FreightTemplateRegionEntity region = new FreightTemplateRegionEntity();
        region.setTemplateId(1L);
        region.setProvinceCode("110000");
        region.setFee(new BigDecimal("15.00"));
        when(regionRepo.findListByTemplateIds(anyCollection()))
                .thenReturn(Collections.singletonList(region));

        Map<Long, BigDecimal> amounts = new HashMap<>();
        amounts.put(11L, new BigDecimal("50.00"));
        amounts.put(12L, new BigDecimal("200.00"));

        assertEquals(new BigDecimal("20.00"), service.calculate(9L, "110000", amounts));
    }

    @Test
    void freeThresholdMakesMatchedTemplateFree() {
        ProductSpuEntity normal = new ProductSpuEntity();
        normal.setId(11L);
        when(productSpuRepo.getOneById(11L)).thenReturn(normal);
        when(templateRepo.findDefaultByShopId(9L)).thenReturn(shopDefault);
        when(regionRepo.findListByTemplateIds(anyCollection())).thenReturn(Collections.emptyList());

        Map<Long, BigDecimal> amounts = new HashMap<>();
        amounts.put(11L, new BigDecimal("100.00"));

        assertEquals(BigDecimal.ZERO.setScale(2), service.calculate(9L, "110000", amounts));
    }

    @Test
    void noTemplateMeansZeroFreight() {
        ProductSpuEntity normal = new ProductSpuEntity();
        normal.setId(11L);
        when(productSpuRepo.getOneById(11L)).thenReturn(normal);
        when(templateRepo.findDefaultByShopId(9L)).thenReturn(null);

        Map<Long, BigDecimal> amounts = new HashMap<>();
        amounts.put(11L, new BigDecimal("50.00"));

        assertEquals(BigDecimal.ZERO.setScale(2), service.calculate(9L, "110000", amounts));
    }

    private FreightTemplateEntity template(Long id, String name, String fee, String threshold) {
        FreightTemplateEntity entity = new FreightTemplateEntity();
        entity.setId(id);
        entity.setShopId(9L);
        entity.setName(name);
        entity.setDefaultFee(new BigDecimal(fee));
        entity.setFreeThreshold(new BigDecimal(threshold));
        entity.setIsEnabled(true);
        return entity;
    }
}