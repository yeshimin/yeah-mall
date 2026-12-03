package com.yeshimin.yeahboot.merchant.service;

import cn.hutool.core.bean.BeanUtil;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.domain.dto.FreightTemplateRegionDto;
import com.yeshimin.yeahboot.data.domain.dto.FreightTemplateSaveDto;
import com.yeshimin.yeahboot.data.domain.entity.FreightTemplateEntity;
import com.yeshimin.yeahboot.data.domain.entity.FreightTemplateRegionEntity;
import com.yeshimin.yeahboot.data.domain.vo.FreightTemplateVo;
import com.yeshimin.yeahboot.data.repository.FreightTemplateRegionRepo;
import com.yeshimin.yeahboot.data.repository.FreightTemplateRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MchFreightTemplateService {

    private final PermissionService permissionService;
    private final FreightTemplateRepo templateRepo;
    private final FreightTemplateRegionRepo regionRepo;

    public List<FreightTemplateVo> query(Long userId, Long shopId) {
        permissionService.checkShop(userId, shopId);
        List<FreightTemplateEntity> templates = templateRepo.findListByShopId(shopId);
        if (templates.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, List<FreightTemplateRegionEntity>> regionMap = regionRepo.findListByTemplateIds(
                        templates.stream().map(FreightTemplateEntity::getId).collect(Collectors.toList()))
                .stream().collect(Collectors.groupingBy(FreightTemplateRegionEntity::getTemplateId));
        return templates.stream().map(template -> {
            FreightTemplateVo vo = BeanUtil.copyProperties(template, FreightTemplateVo.class);
            vo.setRegions(regionMap.getOrDefault(template.getId(), new ArrayList<>()));
            return vo;
        }).collect(Collectors.toList());
    }

    @Transactional(rollbackFor = Exception.class)
    public FreightTemplateVo save(Long userId, FreightTemplateSaveDto dto) {
        permissionService.checkShop(userId, dto.getShopId());
        this.checkRegions(dto.getRegions());

        FreightTemplateEntity entity;
        boolean create = dto.getId() == null;
        if (create) {
            entity = new FreightTemplateEntity();
            entity.setShopId(dto.getShopId());
            entity.setMchId(userId);
            entity.setIsDefault(templateRepo.lambdaQuery()
                    .eq(FreightTemplateEntity::getShopId, dto.getShopId()).count() == 0);
        } else {
            entity = templateRepo.getOneById(dto.getId());
            if (entity == null || !dto.getShopId().equals(entity.getShopId())) {
                throw new BaseException("运费模板不存在");
            }
        }

        entity.setName(dto.getName().trim());
        entity.setDefaultFee(dto.getDefaultFee());
        entity.setFreeThreshold(dto.getFreeThreshold());
        entity.setIsEnabled(dto.getIsEnabled() == null || dto.getIsEnabled());
        if (dto.getIsDefault() != null && dto.getIsDefault()) {
            entity.setIsDefault(true);
        }
        if (create) {
            entity.insert();
        } else {
            entity.updateById();
        }

        if (Boolean.TRUE.equals(entity.getIsDefault())) {
            templateRepo.lambdaUpdate()
                    .eq(FreightTemplateEntity::getShopId, dto.getShopId())
                    .ne(FreightTemplateEntity::getId, entity.getId())
                    .set(FreightTemplateEntity::getIsDefault, false)
                    .update();
        }

        regionRepo.deleteByTemplateId(entity.getId());
        if (dto.getRegions() != null && !dto.getRegions().isEmpty()) {
            List<FreightTemplateRegionEntity> regions = dto.getRegions().stream().map(region -> {
                FreightTemplateRegionEntity row = new FreightTemplateRegionEntity();
                row.setTemplateId(entity.getId());
                row.setProvinceCode(region.getProvinceCode().trim());
                row.setProvinceName(region.getProvinceName().trim());
                row.setFee(region.getFee());
                row.setFreeThreshold(region.getFreeThreshold());
                return row;
            }).collect(Collectors.toList());
            regionRepo.saveBatch(regions);
        }

        FreightTemplateVo vo = BeanUtil.copyProperties(entity, FreightTemplateVo.class);
        vo.setRegions(regionRepo.findListByTemplateId(entity.getId()));
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public void setDefault(Long userId, Long shopId, Long id) {
        permissionService.checkShop(userId, shopId);
        FreightTemplateEntity entity = templateRepo.getOneById(id);
        if (entity == null || !shopId.equals(entity.getShopId())) {
            throw new BaseException("运费模板不存在");
        }
        templateRepo.lambdaUpdate()
                .eq(FreightTemplateEntity::getShopId, shopId)
                .set(FreightTemplateEntity::getIsDefault, false)
                .update();
        templateRepo.lambdaUpdate()
                .eq(FreightTemplateEntity::getId, id)
                .set(FreightTemplateEntity::getIsDefault, true)
                .update();
    }

    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Long shopId, Long id) {
        permissionService.checkShop(userId, shopId);
        FreightTemplateEntity entity = templateRepo.getOneById(id);
        if (entity == null || !shopId.equals(entity.getShopId())) {
            throw new BaseException("运费模板不存在");
        }
        boolean wasDefault = Boolean.TRUE.equals(entity.getIsDefault());
        templateRepo.removeById(id);
        regionRepo.deleteByTemplateId(id);
        if (wasDefault) {
            FreightTemplateEntity next = templateRepo.findListByShopId(shopId).stream()
                    .filter(item -> Boolean.TRUE.equals(item.getIsEnabled())).findFirst().orElse(null);
            if (next != null) {
                templateRepo.lambdaUpdate()
                        .eq(FreightTemplateEntity::getId, next.getId())
                        .set(FreightTemplateEntity::getIsDefault, true)
                        .update();
            }
        }
    }

    private void checkRegions(List<FreightTemplateRegionDto> regions) {
        if (regions == null) {
            return;
        }
        Set<String> provinceCodes = new HashSet<>();
        for (FreightTemplateRegionDto region : regions) {
            String code = region.getProvinceCode() == null ? "" : region.getProvinceCode().trim();
            if (code.isEmpty() || !provinceCodes.add(code)) {
                throw new BaseException("省份编码不能为空且不能重复");
            }
            if (region.getFee() == null || region.getFee().compareTo(BigDecimal.ZERO) < 0) {
                throw new BaseException("省份运费不能小于0");
            }
        }
    }
}