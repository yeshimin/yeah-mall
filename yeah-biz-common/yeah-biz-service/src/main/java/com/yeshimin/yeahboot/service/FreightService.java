package com.yeshimin.yeahboot.service;

import cn.hutool.core.util.StrUtil;
import com.yeshimin.yeahboot.data.domain.entity.FreightTemplateEntity;
import com.yeshimin.yeahboot.data.domain.entity.FreightTemplateRegionEntity;
import com.yeshimin.yeahboot.data.domain.entity.ProductSpuEntity;
import com.yeshimin.yeahboot.data.repository.FreightTemplateRegionRepo;
import com.yeshimin.yeahboot.data.repository.FreightTemplateRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpuRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 店铺运费计算
 */
@Service
@RequiredArgsConstructor
public class FreightService {

    private final FreightTemplateRepo templateRepo;
    private final FreightTemplateRegionRepo regionRepo;
    private final ProductSpuRepo productSpuRepo;

    /**
     * 按店铺和收货省份计算运费；同一模板合并，不同模板取最高值。
     *
     * @param shopId      店铺ID
     * @param provinceCode 收货省份编码
     * @param spuAmounts  SPU 商品金额，key 为 SPU ID
     */
    public BigDecimal calculate(Long shopId, String provinceCode, Map<Long, BigDecimal> spuAmounts) {
        if (shopId == null || spuAmounts == null || spuAmounts.isEmpty()) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        Map<Long, FreightTemplateEntity> templateMap = new HashMap<>();
        Map<Long, BigDecimal> templateAmounts = new LinkedHashMap<>();
        for (Map.Entry<Long, BigDecimal> entry : spuAmounts.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null
                    || entry.getValue().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            FreightTemplateEntity template = this.resolveTemplate(shopId, entry.getKey());
            if (template == null) {
                continue;
            }
            templateMap.put(template.getId(), template);
            templateAmounts.merge(template.getId(), entry.getValue(), BigDecimal::add);
        }
        if (templateAmounts.isEmpty()) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        Map<Long, Map<String, FreightTemplateRegionEntity>> regionMap =
                this.queryRegionMap(templateAmounts.keySet());
        BigDecimal maxFee = BigDecimal.ZERO;
        for (Map.Entry<Long, BigDecimal> entry : templateAmounts.entrySet()) {
            FreightTemplateEntity template = templateMap.get(entry.getKey());
            BigDecimal fee = this.calculateTemplateFee(template,
                    regionMap.getOrDefault(entry.getKey(), new HashMap<>()),
                    provinceCode, entry.getValue());
            if (fee.compareTo(maxFee) > 0) {
                maxFee = fee;
            }
        }
        return maxFee.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * 解析 SPU 使用的模板；SPU 覆盖无效时回退店铺默认模板。
     */
    public FreightTemplateEntity resolveTemplate(Long shopId, Long spuId) {
        ProductSpuEntity spu = productSpuRepo.getOneById(spuId);
        if (spu != null && spu.getFreightTemplateId() != null) {
            FreightTemplateEntity override = templateRepo.findEnabledByIdAndShopId(
                    spu.getFreightTemplateId(), shopId);
            if (override != null) {
                return override;
            }
        }
        return templateRepo.findDefaultByShopId(shopId);
    }

    private BigDecimal calculateTemplateFee(FreightTemplateEntity template,
                                            Map<String, FreightTemplateRegionEntity> regions,
                                            String provinceCode, BigDecimal amount) {
        if (template == null) {
            return BigDecimal.ZERO;
        }
        FreightTemplateRegionEntity region = StrUtil.isBlank(provinceCode)
                ? null : regions.get(provinceCode);
        BigDecimal fee = region != null && region.getFee() != null
                ? region.getFee() : template.getDefaultFee();
        BigDecimal freeThreshold = region != null && region.getFreeThreshold() != null
                ? region.getFreeThreshold() : template.getFreeThreshold();
        if (fee == null || fee.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        if (freeThreshold != null && freeThreshold.compareTo(BigDecimal.ZERO) > 0
                && amount.compareTo(freeThreshold) >= 0) {
            return BigDecimal.ZERO;
        }
        return fee;
    }

    private Map<Long, Map<String, FreightTemplateRegionEntity>> queryRegionMap(
            Iterable<Long> templateIds) {
        List<Long> ids = new ArrayList<>();
        templateIds.forEach(ids::add);
        if (ids.isEmpty()) {
            return new HashMap<>();
        }
        List<FreightTemplateRegionEntity> regions = regionRepo.findListByTemplateIds(ids);
        Map<Long, Map<String, FreightTemplateRegionEntity>> result = new HashMap<>();
        for (FreightTemplateRegionEntity region : regions) {
            if (StrUtil.isBlank(region.getProvinceCode())) {
                continue;
            }
            result.computeIfAbsent(region.getTemplateId(), key -> new HashMap<>())
                    .put(region.getProvinceCode(), region);
        }
        return result;
    }
}