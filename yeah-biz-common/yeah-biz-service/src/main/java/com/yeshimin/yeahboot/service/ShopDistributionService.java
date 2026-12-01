package com.yeshimin.yeahboot.service;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.common.enums.DistributionCommissionStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.DistributionCommissionTypeEnum;
import com.yeshimin.yeahboot.data.common.enums.DistributionEventTypeEnum;
import com.yeshimin.yeahboot.data.common.enums.DistributionProductScopeEnum;
import com.yeshimin.yeahboot.data.common.enums.DistributionPromoterStatusEnum;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionCommissionEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionConfigEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionEventEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPayoutEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionProductRateEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPromoterEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionRelationEntity;
import com.yeshimin.yeahboot.data.domain.entity.MemberEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.domain.entity.ProductSpuEntity;
import com.yeshimin.yeahboot.data.domain.entity.ShopEntity;
import com.yeshimin.yeahboot.data.domain.vo.DistributionCenterVo;
import com.yeshimin.yeahboot.data.domain.vo.DistributionProductRateVo;
import com.yeshimin.yeahboot.data.domain.vo.DistributionStatsVo;
import com.yeshimin.yeahboot.data.domain.vo.DistributionTeamMemberVo;
import com.yeshimin.yeahboot.data.repository.MchDistributionCommissionRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionConfigRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionEventRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionPayoutRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionProductRateRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionPromoterRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionRelationRepo;
import com.yeshimin.yeahboot.data.repository.MemberRepo;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpuRepo;
import com.yeshimin.yeahboot.data.domain.dto.MchDistributionConfigSaveDto;
import com.yeshimin.yeahboot.data.domain.dto.MchDistributionProductRateSaveDto;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 店铺分销基础服务：配置、推广员、邀请关系、商品费率
 */
@Service
@RequiredArgsConstructor
public class ShopDistributionService {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
    private static final String INVITE_CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final MchDistributionConfigRepo configRepo;
    private final MchDistributionPromoterRepo promoterRepo;
    private final MchDistributionRelationRepo relationRepo;
    private final MchDistributionEventRepo eventRepo;
    private final MchDistributionProductRateRepo productRateRepo;
    private final MchDistributionCommissionRepo commissionRepo;
    private final MchDistributionPayoutRepo payoutRepo;
    private final MemberRepo memberRepo;
    private final ProductSpuRepo productSpuRepo;
    private final OrderRepo orderRepo;

    // ================================================================================
    // 配置
    // ================================================================================

    public MchDistributionConfigEntity findConfig(Long shopId) {
        return configRepo.findByShopId(shopId);
    }

    public MchDistributionConfigEntity configOrDefault(Long shopId, Long mchId) {
        MchDistributionConfigEntity config = configRepo.findByShopId(shopId);
        if (config != null) {
            return config;
        }
        MchDistributionConfigEntity defaults = new MchDistributionConfigEntity();
        defaults.setMchId(mchId);
        defaults.setShopId(shopId);
        defaults.setIsEnabled(false);
        defaults.setLevelCount(1);
        defaults.setLevel1Rate(BigDecimal.ZERO);
        defaults.setLevel2Rate(BigDecimal.ZERO);
        defaults.setProductScope(Integer.valueOf(DistributionProductScopeEnum.ALL.getValue()));
        defaults.setFreezeDays(7);
        defaults.setMinPayoutAmount(BigDecimal.ZERO);
        defaults.setApplyAudit(true);
        defaults.setRemark("");
        return defaults;
    }

    @Transactional(rollbackFor = Exception.class)
    public MchDistributionConfigEntity saveConfig(ShopEntity shop, MchDistributionConfigSaveDto dto) {
        this.validateRates(dto.getLevel1Rate(), dto.getLevel2Rate());
        MchDistributionConfigEntity config = configRepo.findByShopId(shop.getId());
        if (config == null) {
            config = new MchDistributionConfigEntity();
            config.setMchId(shop.getMchId());
            config.setShopId(shop.getId());
        }
        config.setIsEnabled(dto.getIsEnabled());
        config.setLevelCount(dto.getLevelCount());
        config.setLevel1Rate(this.scaleRate(dto.getLevel1Rate()));
        config.setLevel2Rate(this.scaleRate(dto.getLevel2Rate()));
        config.setProductScope(dto.getProductScope());
        config.setFreezeDays(dto.getFreezeDays());
        config.setMinPayoutAmount(this.scaleMoney(dto.getMinPayoutAmount()));
        config.setApplyAudit(dto.getApplyAudit());
        config.setRemark(StrUtil.blankToDefault(dto.getRemark(), ""));
        if (config.getId() == null) {
            config.insert();
        } else {
            config.updateById();
        }
        return config;
    }

    // ================================================================================
    // 推广员
    // ================================================================================

    @Transactional(rollbackFor = Exception.class)
    public MchDistributionPromoterEntity applyPromoter(ShopEntity shop, Long memberId, String remark) {
        MchDistributionConfigEntity config = configRepo.findByShopId(shop.getId());
        if (config == null || !Boolean.TRUE.equals(config.getIsEnabled())) {
            throw new BaseException("当前店铺未开启分销");
        }
        MchDistributionPromoterEntity existing =
                promoterRepo.findByShopIdAndMemberId(shop.getId(), memberId);
        if (existing != null) {
            if (DistributionPromoterStatusEnum.APPROVED.getValue().equals(existing.getStatus())
                    || DistributionPromoterStatusEnum.PENDING.getValue().equals(existing.getStatus())) {
                return existing;
            }
            existing.setStatus(Boolean.TRUE.equals(config.getApplyAudit())
                    ? DistributionPromoterStatusEnum.PENDING.getValue()
                    : DistributionPromoterStatusEnum.APPROVED.getValue());
            existing.setApplyRemark(StrUtil.blankToDefault(remark, ""));
            if (!Boolean.TRUE.equals(config.getApplyAudit())) {
                existing.setAuditTime(LocalDateTime.now());
                existing.setAuditBy("system");
            }
            existing.updateById();
            return existing;
        }

        MchDistributionPromoterEntity promoter = new MchDistributionPromoterEntity();
        promoter.setMchId(shop.getMchId());
        promoter.setShopId(shop.getId());
        promoter.setMemberId(memberId);
        promoter.setInviteCode(this.generateInviteCode());
        promoter.setStatus(Boolean.TRUE.equals(config.getApplyAudit())
                ? DistributionPromoterStatusEnum.PENDING.getValue()
                : DistributionPromoterStatusEnum.APPROVED.getValue());
        promoter.setApplyRemark(StrUtil.blankToDefault(remark, ""));
        promoter.setAuditRemark("");
        if (!Boolean.TRUE.equals(config.getApplyAudit())) {
            promoter.setAuditTime(LocalDateTime.now());
            promoter.setAuditBy("system");
        }
        try {
            promoter.insert();
        } catch (DuplicateKeyException e) {
            MchDistributionPromoterEntity duplicated =
                    promoterRepo.findByShopIdAndMemberId(shop.getId(), memberId);
            if (duplicated != null) {
                return duplicated;
            }
            throw e;
        }
        return promoter;
    }

    public MchDistributionPromoterEntity auditPromoter(
            Long shopId, Long id, boolean approved, String remark, String auditBy) {
        MchDistributionPromoterEntity promoter = promoterRepo.getOneById(id, "推广员不存在");
        if (!Objects.equals(promoter.getShopId(), shopId)) {
            throw new BaseException("推广员不属于当前店铺");
        }
        if (!DistributionPromoterStatusEnum.PENDING.getValue().equals(promoter.getStatus())) {
            throw new BaseException("仅待审核推广员可以审核");
        }
        promoter.setStatus(approved
                ? DistributionPromoterStatusEnum.APPROVED.getValue()
                : DistributionPromoterStatusEnum.REJECTED.getValue());
        promoter.setAuditRemark(StrUtil.blankToDefault(remark, ""));
        promoter.setAuditTime(LocalDateTime.now());
        promoter.setAuditBy(StrUtil.blankToDefault(auditBy, ""));
        promoter.updateById();
        return promoter;
    }

    public MchDistributionPromoterEntity setPromoterEnabled(Long shopId, Long id, boolean enabled) {
        MchDistributionPromoterEntity promoter = promoterRepo.getOneById(id, "推广员不存在");
        if (!Objects.equals(promoter.getShopId(), shopId)) {
            throw new BaseException("推广员不属于当前店铺");
        }
        if (enabled) {
            if (!DistributionPromoterStatusEnum.DISABLED.getValue().equals(promoter.getStatus())
                    && !DistributionPromoterStatusEnum.APPROVED.getValue().equals(promoter.getStatus())) {
                throw new BaseException("当前推广员状态不支持启用");
            }
            promoter.setStatus(DistributionPromoterStatusEnum.APPROVED.getValue());
        } else {
            if (!DistributionPromoterStatusEnum.APPROVED.getValue().equals(promoter.getStatus())) {
                throw new BaseException("仅已通过推广员可以停用");
            }
            promoter.setStatus(DistributionPromoterStatusEnum.DISABLED.getValue());
        }
        promoter.updateById();
        return promoter;
    }

    public IPage<MchDistributionPromoterEntity> pagePromoters(
            Long shopId, String status, String keyword, Page<MchDistributionPromoterEntity> page) {
        LambdaQueryWrapper<MchDistributionPromoterEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MchDistributionPromoterEntity::getShopId, shopId);
        if (StrUtil.isNotBlank(status)) {
            wrapper.eq(MchDistributionPromoterEntity::getStatus, status);
        }
        if (StrUtil.isNotBlank(keyword)) {
            Set<Long> memberIds = this.searchMemberIds(keyword);
            if (memberIds.isEmpty()) {
                return page;
            }
            wrapper.in(MchDistributionPromoterEntity::getMemberId, memberIds);
        }
        wrapper.orderByDesc(MchDistributionPromoterEntity::getCreateTime)
                .orderByDesc(MchDistributionPromoterEntity::getId);
        IPage<MchDistributionPromoterEntity> result = promoterRepo.page(page, wrapper);
        this.enrichPromoters(result.getRecords());
        return result;
    }

    public List<MchDistributionPromoterEntity> listApprovedPromoters(Long shopId) {
        return promoterRepo.lambdaQuery()
                .eq(MchDistributionPromoterEntity::getShopId, shopId)
                .eq(MchDistributionPromoterEntity::getStatus,
                        DistributionPromoterStatusEnum.APPROVED.getValue())
                .list();
    }

    // ================================================================================
    // 邀请关系
    // ================================================================================

    @Transactional(rollbackFor = Exception.class)
    public boolean bindRelation(String inviteCode, Long inviteeMemberId, String source) {
        return this.bindRelation(inviteCode, inviteeMemberId, source, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean bindRelation(String inviteCode, Long inviteeMemberId, String source,
                                Long contextShopId) {
        if (StrUtil.isBlank(inviteCode) || inviteeMemberId == null) {
            return false;
        }
        MchDistributionPromoterEntity promoter = promoterRepo.findByInviteCode(inviteCode.trim().toUpperCase());
        if (promoter == null
                || !DistributionPromoterStatusEnum.APPROVED.getValue().equals(promoter.getStatus())) {
            return false;
        }
        // 独立店铺 App 必须绑定当前店铺的邀请码；平台商城允许按邀请码自身店铺绑定。
        if (contextShopId != null && !Objects.equals(contextShopId, promoter.getShopId())) {
            return false;
        }
        // 不能邀请自己
        if (Objects.equals(promoter.getMemberId(), inviteeMemberId)) {
            return false;
        }
        // 同一店铺每个被邀请人只能绑定一次
        if (relationRepo.findByShopIdAndInviteeMemberId(promoter.getShopId(), inviteeMemberId) != null) {
            return false;
        }
        // 两级分销下禁止形成 A→B→A 的循环
        MchDistributionRelationEntity inviterRelation =
                relationRepo.findByShopIdAndInviteeMemberId(promoter.getShopId(), promoter.getMemberId());
        if (inviterRelation != null
                && Objects.equals(inviterRelation.getPromoterMemberId(), inviteeMemberId)) {
            return false;
        }

        MchDistributionRelationEntity relation = new MchDistributionRelationEntity();
        relation.setMchId(promoter.getMchId());
        relation.setShopId(promoter.getShopId());
        relation.setPromoterMemberId(promoter.getMemberId());
        relation.setInviteeMemberId(inviteeMemberId);
        relation.setBindSource(StrUtil.blankToDefault(source, "register"));
        relation.setBindTime(LocalDateTime.now());
        try {
            relation.insert();
        } catch (DuplicateKeyException e) {
            return false;
        }
        this.recordEvent(promoter, inviteeMemberId,
                "register".equals(relation.getBindSource())
                        ? DistributionEventTypeEnum.REGISTER : DistributionEventTypeEnum.LOGIN,
                null, "", BigDecimal.ZERO);
        return true;
    }

    public void recordLoginEvents(Long memberId) {
        List<MchDistributionRelationEntity> relations = relationRepo.listByInviteeMemberId(memberId);
        if (relations.isEmpty()) {
            return;
        }
        for (MchDistributionRelationEntity relation : relations) {
            MchDistributionPromoterEntity promoter =
                    promoterRepo.findByShopIdAndMemberId(relation.getShopId(), relation.getPromoterMemberId());
            if (promoter == null
                    || !DistributionPromoterStatusEnum.APPROVED.getValue().equals(promoter.getStatus())) {
                continue;
            }
            this.recordEvent(promoter, memberId, DistributionEventTypeEnum.LOGIN,
                    null, "", BigDecimal.ZERO);
        }
    }

    public void recordVisitEvent(String inviteCode, Long memberId) {
        this.recordVisitEvent(inviteCode, memberId, null);
    }

    public void recordVisitEvent(String inviteCode, Long memberId, Long contextShopId) {
        if (StrUtil.isBlank(inviteCode)) {
            return;
        }
        MchDistributionPromoterEntity promoter = promoterRepo.findByInviteCode(inviteCode.trim().toUpperCase());
        if (promoter == null
                || !DistributionPromoterStatusEnum.APPROVED.getValue().equals(promoter.getStatus())) {
            return;
        }
        if (contextShopId != null && !Objects.equals(contextShopId, promoter.getShopId())) {
            return;
        }
        this.recordEvent(promoter, memberId, DistributionEventTypeEnum.VISIT,
                null, "", BigDecimal.ZERO);
    }

    /**
     * 解析订单归属的两级推广员
     */
    public Map<Integer, Long> resolvePromoters(Long shopId, Long inviteeMemberId) {
        Map<Integer, Long> result = new LinkedHashMap<>();
        MchDistributionConfigEntity config = configRepo.findByShopId(shopId);
        if (config == null || !Boolean.TRUE.equals(config.getIsEnabled())) {
            return result;
        }
        MchDistributionRelationEntity relation =
                relationRepo.findByShopIdAndInviteeMemberId(shopId, inviteeMemberId);
        if (relation == null) {
            return result;
        }
        MchDistributionPromoterEntity level1 =
                promoterRepo.findByShopIdAndMemberId(shopId, relation.getPromoterMemberId());
        if (level1 == null
                || !DistributionPromoterStatusEnum.APPROVED.getValue().equals(level1.getStatus())) {
            return result;
        }
        result.put(1, level1.getMemberId());

        int levelCount = config.getLevelCount() == null ? 1 : Math.min(config.getLevelCount(), 2);
        if (levelCount < 2) {
            return result;
        }
        MchDistributionRelationEntity parentRelation =
                relationRepo.findByShopIdAndInviteeMemberId(shopId, level1.getMemberId());
        if (parentRelation == null || Objects.equals(parentRelation.getPromoterMemberId(), inviteeMemberId)) {
            return result;
        }
        MchDistributionPromoterEntity level2 =
                promoterRepo.findByShopIdAndMemberId(shopId, parentRelation.getPromoterMemberId());
        if (level2 != null
                && DistributionPromoterStatusEnum.APPROVED.getValue().equals(level2.getStatus())
                && !Objects.equals(level2.getMemberId(), level1.getMemberId())) {
            result.put(2, level2.getMemberId());
        }
        return result;
    }

    // ================================================================================
    // 商品费率
    // ================================================================================

    public MchDistributionProductRateEntity findProductRate(Long shopId, Long spuId) {
        return productRateRepo.findByShopIdAndSpuId(shopId, spuId);
    }

    @Transactional(rollbackFor = Exception.class)
    public MchDistributionProductRateEntity saveProductRate(
            ShopEntity shop, MchDistributionProductRateSaveDto dto) {
        ProductSpuEntity spu = productSpuRepo.findOneById(dto.getSpuId());
        if (spu == null || !Objects.equals(spu.getShopId(), shop.getId())) {
            throw new BaseException("商品不存在或不属于当前店铺");
        }
        this.validateRates(dto.getLevel1Rate(), dto.getLevel2Rate());
        MchDistributionProductRateEntity rate = productRateRepo.findByShopIdAndSpuId(
                shop.getId(), dto.getSpuId());
        if (rate == null) {
            rate = new MchDistributionProductRateEntity();
            rate.setMchId(shop.getMchId());
            rate.setShopId(shop.getId());
            rate.setSpuId(dto.getSpuId());
        }
        rate.setLevel1Rate(dto.getLevel1Rate() == null ? null : this.scaleRate(dto.getLevel1Rate()));
        rate.setLevel2Rate(dto.getLevel2Rate() == null ? null : this.scaleRate(dto.getLevel2Rate()));
        rate.setIsEnabled(dto.getIsEnabled());
        if (rate.getId() == null) {
            rate.insert();
        } else {
            rate.updateById();
        }
        return rate;
    }

    public void deleteProductRate(Long shopId, Long spuId) {
        MchDistributionProductRateEntity rate = productRateRepo.findByShopIdAndSpuId(shopId, spuId);
        if (rate != null) {
            rate.deleteById();
        }
    }

    public IPage<DistributionProductRateVo> pageProductRates(
            Long shopId, String keyword, Page<ProductSpuEntity> page) {
        MchDistributionConfigEntity config = configRepo.findByShopId(shopId);
        LambdaQueryWrapper<ProductSpuEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProductSpuEntity::getShopId, shopId);
        if (StrUtil.isNotBlank(keyword)) {
            wrapper.like(ProductSpuEntity::getName, keyword.trim());
        }
        wrapper.orderByDesc(ProductSpuEntity::getCreateTime)
                .orderByDesc(ProductSpuEntity::getId);
        IPage<ProductSpuEntity> spuPage = productSpuRepo.page(page, wrapper);

        Map<Long, MchDistributionProductRateEntity> rateMap = productRateRepo.listByShopId(shopId)
                .stream()
                .collect(Collectors.toMap(MchDistributionProductRateEntity::getSpuId,
                        Function.identity(), (left, right) -> left));

        List<DistributionProductRateVo> records = new ArrayList<>();
        for (ProductSpuEntity spu : spuPage.getRecords()) {
            MchDistributionProductRateEntity rate = rateMap.get(spu.getId());
            DistributionProductRateVo vo = new DistributionProductRateVo();
            vo.setSpuId(spu.getId());
            vo.setSpuName(spu.getName());
            vo.setSpuMainImage(spu.getMainImage());
            vo.setHasOverride(rate != null);
            vo.setLevel1Rate(rate == null ? null : rate.getLevel1Rate());
            vo.setLevel2Rate(rate == null ? null : rate.getLevel2Rate());
            boolean scopeAll = config != null
                    && DistributionProductScopeEnum.ALL.getValue()
                    .equals(String.valueOf(config.getProductScope()));
            vo.setIsEnabled(rate != null ? rate.getIsEnabled() : scopeAll);
            vo.setDefaultLevel1Rate(config == null ? BigDecimal.ZERO : config.getLevel1Rate());
            vo.setDefaultLevel2Rate(config == null ? BigDecimal.ZERO : config.getLevel2Rate());
            records.add(vo);
        }
        IPage<DistributionProductRateVo> result = new Page<>(
                spuPage.getCurrent(), spuPage.getSize(), spuPage.getTotal());
        result.setRecords(records);
        return result;
    }

    // ================================================================================
    // 统计与 App 视图
    // ================================================================================

    public DistributionStatsVo merchantStats(Long shopId) {
        DistributionStatsVo stats = new DistributionStatsVo();
        stats.setPromoterCount(promoterRepo.countByShopIdAndStatus(
                shopId, DistributionPromoterStatusEnum.APPROVED.getValue()));
        stats.setPendingPromoterCount(promoterRepo.countByShopIdAndStatus(
                shopId, DistributionPromoterStatusEnum.PENDING.getValue()));
        stats.setInviteeCount(relationRepo.countByShopId(shopId));
        // 订单数和金额按订单主表统计一次，避免一级/二级事件重复累加。
        Set<Long> distributionOrderIds = eventRepo.listByShopIdAndType(
                        shopId, DistributionEventTypeEnum.ORDER.getValue())
                .stream()
                .map(MchDistributionEventEntity::getOrderId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        stats.setOrderCount((long) distributionOrderIds.size());
        stats.setOrderAmount(orderRepo.findListByIds(distributionOrderIds).stream()
                .map(OrderEntity::getFinalAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add));

        LocalDateTime now = LocalDateTime.now();
        for (MchDistributionCommissionEntity commission : commissionRepo.listByShopId(shopId)) {
            BigDecimal amount = commission.getAmount() == null
                    ? BigDecimal.ZERO : commission.getAmount();
            String status = commission.getStatus();
            if (DistributionCommissionStatusEnum.CANCELED.getValue().equals(status)) {
                stats.setCanceledCommission(stats.getCanceledCommission().add(amount));
            } else if (DistributionCommissionStatusEnum.SETTLED.getValue().equals(status)) {
                stats.setSettledCommission(stats.getSettledCommission().add(amount));
            } else if (DistributionCommissionStatusEnum.PENDING.getValue().equals(status)) {
                if (commission.getAvailableTime() != null && !commission.getAvailableTime().isAfter(now)) {
                    stats.setAvailableCommission(stats.getAvailableCommission().add(amount));
                } else {
                    stats.setPendingCommission(stats.getPendingCommission().add(amount));
                }
            } else {
                stats.setPendingCommission(stats.getPendingCommission().add(amount));
            }
        }
        return stats;
    }

    /**
     * 会员在所有店铺的推广员记录（跨店列表，店铺可见性由调用方过滤）
     */
    public List<MchDistributionPromoterEntity> listPromotersByMember(Long memberId) {
        return promoterRepo.listByMemberId(memberId);
    }

    public DistributionCenterVo center(Long shopId, Long memberId) {
        DistributionCenterVo vo = new DistributionCenterVo();
        MchDistributionConfigEntity config = configRepo.findByShopId(shopId);
        vo.setEnabled(config != null && Boolean.TRUE.equals(config.getIsEnabled()));
        vo.setLevelCount(config == null ? 1 : config.getLevelCount());
        vo.setProductScope(config == null ? 1 : config.getProductScope());
        if (memberId == null) {
            // 匿名访问：仅返回店铺级配置，推广员与佣金数据登录后再返回
            return vo;
        }

        MchDistributionPromoterEntity promoter =
                promoterRepo.findByShopIdAndMemberId(shopId, memberId);
        vo.setPromoterStatus(promoter == null ? null : promoter.getStatus());
        vo.setInviteCode(promoter != null
                && DistributionPromoterStatusEnum.APPROVED.getValue().equals(promoter.getStatus())
                ? promoter.getInviteCode() : null);

        List<MchDistributionRelationEntity> level1Relations =
                relationRepo.listByShopIdAndPromoterMemberId(shopId, memberId);
        vo.setLevel1Count((long) level1Relations.size());
        Set<Long> level1Ids = level1Relations.stream()
                .map(MchDistributionRelationEntity::getInviteeMemberId)
                .collect(Collectors.toSet());
        long level2Count = relationRepo.listByShopId(shopId).stream()
                .filter(relation -> level1Ids.contains(relation.getPromoterMemberId()))
                .count();
        vo.setLevel2Count(level2Count);

        LocalDateTime now = LocalDateTime.now();
        for (MchDistributionCommissionEntity commission : commissionRepo.listByPromoter(shopId, memberId)) {
            BigDecimal amount = commission.getAmount() == null
                    ? BigDecimal.ZERO : commission.getAmount();
            String status = commission.getStatus();
            if (DistributionCommissionStatusEnum.CANCELED.getValue().equals(status)) {
                continue;
            }
            vo.setTotalCommission(vo.getTotalCommission().add(amount));
            if (DistributionCommissionStatusEnum.WAIT_ORDER.getValue().equals(status)) {
                vo.setExpectedCommission(vo.getExpectedCommission().add(amount));
            } else if (DistributionCommissionStatusEnum.SETTLED.getValue().equals(status)) {
                vo.setSettledCommission(vo.getSettledCommission().add(amount));
            } else if (DistributionCommissionStatusEnum.PENDING.getValue().equals(status)
                    && commission.getAvailableTime() != null
                    && !commission.getAvailableTime().isAfter(now)) {
                vo.setAvailableCommission(vo.getAvailableCommission().add(amount));
            } else if (DistributionCommissionStatusEnum.PENDING.getValue().equals(status)
                    || DistributionCommissionStatusEnum.PAYING.getValue().equals(status)) {
                vo.setPendingCommission(vo.getPendingCommission().add(amount));
            }
        }
        return vo;
    }

    public List<DistributionTeamMemberVo> team(Long shopId, Long memberId, Integer level) {
        List<MchDistributionRelationEntity> level1 =
                relationRepo.listByShopIdAndPromoterMemberId(shopId, memberId);
        List<MchDistributionRelationEntity> relations;
        if (level != null && level == 1) {
            relations = level1;
        } else if (level != null && level == 2) {
            Set<Long> level1Ids = level1.stream()
                    .map(MchDistributionRelationEntity::getInviteeMemberId)
                    .collect(Collectors.toSet());
            relations = relationRepo.listByShopId(shopId).stream()
                    .filter(relation -> level1Ids.contains(relation.getPromoterMemberId()))
                    .collect(Collectors.toList());
        } else {
            Set<Long> level1Ids = level1.stream()
                    .map(MchDistributionRelationEntity::getInviteeMemberId)
                    .collect(Collectors.toSet());
            relations = new ArrayList<>(level1);
            relations.addAll(relationRepo.listByShopId(shopId).stream()
                    .filter(relation -> level1Ids.contains(relation.getPromoterMemberId()))
                    .collect(Collectors.toList()));
        }
        if (relations.isEmpty()) {
            return Collections.emptyList();
        }

        Set<Long> memberIds = relations.stream()
                .map(MchDistributionRelationEntity::getInviteeMemberId)
                .collect(Collectors.toSet());
        Map<Long, MemberEntity> memberMap = memberRepo.findListByIds(memberIds).stream()
                .collect(Collectors.toMap(MemberEntity::getId, Function.identity(), (left, right) -> left));

        // 当前推广员名下订单事件按被邀请人聚合，用于团队成交展示。
        Map<Long, List<MchDistributionEventEntity>> orderEventMap =
                eventRepo.listByShopIdAndPromoterAndType(shopId, memberId,
                                DistributionEventTypeEnum.ORDER.getValue())
                        .stream()
                        .filter(event -> event.getInviteeMemberId() != null)
                        .collect(Collectors.groupingBy(MchDistributionEventEntity::getInviteeMemberId));

        Set<Long> level1Ids = level1.stream()
                .map(MchDistributionRelationEntity::getInviteeMemberId)
                .collect(Collectors.toSet());

        List<DistributionTeamMemberVo> result = new ArrayList<>();
        for (MchDistributionRelationEntity relation : relations) {
            MemberEntity member = memberMap.get(relation.getInviteeMemberId());
            DistributionTeamMemberVo vo = new DistributionTeamMemberVo();
            vo.setMemberId(relation.getInviteeMemberId());
            vo.setNickname(member == null ? "" : StrUtil.blankToDefault(member.getNickname(), member.getAccount()));
            vo.setAvatar(member == null ? "" : member.getAvatar());
            vo.setLevel(level1Ids.contains(relation.getInviteeMemberId()) ? 1 : 2);
            vo.setBindTime(relation.getBindTime());
            List<MchDistributionEventEntity> events =
                    orderEventMap.getOrDefault(relation.getInviteeMemberId(), Collections.emptyList());
            vo.setOrderCount((long) events.size());
            vo.setOrderAmount(events.stream()
                    .map(MchDistributionEventEntity::getAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add));
            result.add(vo);
        }
        result.sort(Comparator.comparing(DistributionTeamMemberVo::getBindTime,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    public IPage<MchDistributionRelationEntity> pageRelations(
            Long shopId, Long promoterMemberId, String keyword,
            Page<MchDistributionRelationEntity> page) {
        LambdaQueryWrapper<MchDistributionRelationEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MchDistributionRelationEntity::getShopId, shopId);
        if (promoterMemberId != null) {
            wrapper.eq(MchDistributionRelationEntity::getPromoterMemberId, promoterMemberId);
        }
        if (StrUtil.isNotBlank(keyword)) {
            Set<Long> memberIds = this.searchMemberIds(keyword);
            if (memberIds.isEmpty()) {
                return page;
            }
            wrapper.and(w -> w.in(MchDistributionRelationEntity::getPromoterMemberId, memberIds)
                    .or().in(MchDistributionRelationEntity::getInviteeMemberId, memberIds));
        }
        wrapper.orderByDesc(MchDistributionRelationEntity::getBindTime, MchDistributionRelationEntity::getId);
        IPage<MchDistributionRelationEntity> result = relationRepo.page(page, wrapper);
        this.enrichRelations(result.getRecords());
        return result;
    }

    public IPage<MchDistributionCommissionEntity> pageCommissions(
            Long shopId, Long promoterMemberId, String status, String orderNo,
            Page<MchDistributionCommissionEntity> page) {
        LambdaQueryWrapper<MchDistributionCommissionEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MchDistributionCommissionEntity::getShopId, shopId);
        if (promoterMemberId != null) {
            wrapper.eq(MchDistributionCommissionEntity::getPromoterMemberId, promoterMemberId);
        }
        if (StrUtil.isNotBlank(status)) {
            if ("available".equals(status)) {
                wrapper.eq(MchDistributionCommissionEntity::getStatus,
                                DistributionCommissionStatusEnum.PENDING.getValue())
                        .le(MchDistributionCommissionEntity::getAvailableTime, LocalDateTime.now());
            } else {
                wrapper.eq(MchDistributionCommissionEntity::getStatus, status);
            }
        }
        if (StrUtil.isNotBlank(orderNo)) {
            wrapper.like(MchDistributionCommissionEntity::getOrderNo, orderNo.trim());
        }
        wrapper.orderByDesc(MchDistributionCommissionEntity::getCreateTime)
                .orderByDesc(MchDistributionCommissionEntity::getId);
        return commissionRepo.page(page, wrapper);
    }

    public IPage<MchDistributionPayoutEntity> pagePayouts(
            Long shopId, Long promoterMemberId, Page<MchDistributionPayoutEntity> page) {
        LambdaQueryWrapper<MchDistributionPayoutEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(MchDistributionPayoutEntity::getShopId, shopId);
        if (promoterMemberId != null) {
            wrapper.eq(MchDistributionPayoutEntity::getPromoterMemberId, promoterMemberId);
        }
        wrapper.orderByDesc(MchDistributionPayoutEntity::getCreateTime)
                .orderByDesc(MchDistributionPayoutEntity::getId);
        IPage<MchDistributionPayoutEntity> result = payoutRepo.page(page, wrapper);
        this.enrichPayouts(result.getRecords());
        return result;
    }

    // ================================================================================
    // 内部方法
    // ================================================================================

    private void recordEvent(MchDistributionPromoterEntity promoter, Long inviteeMemberId,
                             DistributionEventTypeEnum eventType, Long orderId,
                             String orderNo, BigDecimal amount) {
        MchDistributionEventEntity event = new MchDistributionEventEntity();
        event.setMchId(promoter.getMchId());
        event.setShopId(promoter.getShopId());
        event.setPromoterMemberId(promoter.getMemberId());
        event.setInviteeMemberId(inviteeMemberId);
        event.setEventType(eventType.getValue());
        event.setOrderId(orderId);
        event.setOrderNo(StrUtil.blankToDefault(orderNo, ""));
        event.setAmount(amount == null ? BigDecimal.ZERO : amount);
        event.setEventTime(LocalDateTime.now());
        eventRepo.insertIdempotent(event);
    }

    private String generateInviteCode() {
        for (int i = 0; i < 20; i++) {
            String code = RandomUtil.randomString(INVITE_CODE_CHARS, 8);
            if (promoterRepo.findByInviteCode(code) == null) {
                return code;
            }
        }
        throw new BaseException("邀请码生成失败，请重试");
    }

    private void validateRates(BigDecimal level1Rate, BigDecimal level2Rate) {
        if (level1Rate != null && (level1Rate.compareTo(BigDecimal.ZERO) < 0
                || level1Rate.compareTo(ONE_HUNDRED) > 0)) {
            throw new BaseException("一级佣金比例必须在0到100之间");
        }
        if (level2Rate != null && (level2Rate.compareTo(BigDecimal.ZERO) < 0
                || level2Rate.compareTo(ONE_HUNDRED) > 0)) {
            throw new BaseException("二级佣金比例必须在0到100之间");
        }
        BigDecimal total = (level1Rate == null ? BigDecimal.ZERO : level1Rate)
                .add(level2Rate == null ? BigDecimal.ZERO : level2Rate);
        if (total.compareTo(ONE_HUNDRED) > 0) {
            throw new BaseException("一级和二级佣金比例合计不能超过100%");
        }
    }

    private BigDecimal scaleRate(BigDecimal rate) {
        return rate == null ? BigDecimal.ZERO : rate.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal scaleMoney(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount.setScale(2, RoundingMode.HALF_UP);
    }

    private Set<Long> searchMemberIds(String keyword) {
        LambdaQueryWrapper<MemberEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(w -> w.like(MemberEntity::getNickname, keyword)
                        .or().like(MemberEntity::getAccount, keyword)
                        .or().like(MemberEntity::getMobile, keyword))
                .select(MemberEntity::getId);
        return memberRepo.list(wrapper).stream()
                .map(MemberEntity::getId)
                .collect(Collectors.toSet());
    }

    private void enrichRelations(List<MchDistributionRelationEntity> relations) {
        if (relations == null || relations.isEmpty()) {
            return;
        }
        Set<Long> memberIds = new HashSet<>();
        for (MchDistributionRelationEntity relation : relations) {
            memberIds.add(relation.getPromoterMemberId());
            memberIds.add(relation.getInviteeMemberId());
        }
        Map<Long, MemberEntity> memberMap = memberRepo.findListByIds(memberIds).stream()
                .collect(Collectors.toMap(MemberEntity::getId, Function.identity(), (left, right) -> left));

        Map<String, BigDecimal> amountMap = new HashMap<>();
        Map<String, Long> countMap = new HashMap<>();
        for (MchDistributionEventEntity event : eventRepo.listByShopIdAndType(
                relations.get(0).getShopId(), DistributionEventTypeEnum.ORDER.getValue())) {
            if (event.getInviteeMemberId() == null) {
                continue;
            }
            String key = event.getPromoterMemberId() + ":" + event.getInviteeMemberId();
            amountMap.merge(key, event.getAmount() == null ? BigDecimal.ZERO : event.getAmount(),
                    BigDecimal::add);
            countMap.merge(key, 1L, Long::sum);
        }

        for (MchDistributionRelationEntity relation : relations) {
            MemberEntity promoter = memberMap.get(relation.getPromoterMemberId());
            MemberEntity invitee = memberMap.get(relation.getInviteeMemberId());
            if (promoter != null) {
                relation.setPromoterNickname(StrUtil.blankToDefault(
                        promoter.getNickname(), promoter.getAccount()));
            }
            if (invitee != null) {
                relation.setInviteeNickname(StrUtil.blankToDefault(
                        invitee.getNickname(), invitee.getAccount()));
                relation.setInviteeAvatar(invitee.getAvatar());
            }
            String key = relation.getPromoterMemberId() + ":" + relation.getInviteeMemberId();
            relation.setOrderCount(countMap.getOrDefault(key, 0L));
            relation.setOrderAmount(amountMap.getOrDefault(key, BigDecimal.ZERO));
        }
    }

    private void enrichPromoters(List<MchDistributionPromoterEntity> promoters) {
        if (promoters == null || promoters.isEmpty()) {
            return;
        }
        Set<Long> memberIds = promoters.stream()
                .map(MchDistributionPromoterEntity::getMemberId)
                .collect(Collectors.toSet());
        Map<Long, MemberEntity> memberMap = memberRepo.findListByIds(memberIds).stream()
                .collect(Collectors.toMap(MemberEntity::getId, Function.identity(), (left, right) -> left));
        for (MchDistributionPromoterEntity promoter : promoters) {
            MemberEntity member = memberMap.get(promoter.getMemberId());
            if (member != null) {
                promoter.setMemberNickname(member.getNickname());
                promoter.setMemberAvatar(member.getAvatar());
                promoter.setMemberAccount(member.getAccount());
            }
            promoter.setInviteeCount(relationRepo.countByShopIdAndPromoterMemberId(
                    promoter.getShopId(), promoter.getMemberId()));
            promoter.setOrderAmount(eventRepo.sumAmountByPromoterAndType(
                    promoter.getShopId(), promoter.getMemberId(),
                    DistributionEventTypeEnum.ORDER.getValue()));
        }
    }

    private void enrichPayouts(List<MchDistributionPayoutEntity> payouts) {
        if (payouts == null || payouts.isEmpty()) {
            return;
        }
        Set<Long> memberIds = payouts.stream()
                .map(MchDistributionPayoutEntity::getPromoterMemberId)
                .collect(Collectors.toSet());
        Map<Long, MemberEntity> memberMap = memberRepo.findListByIds(memberIds).stream()
                .collect(Collectors.toMap(MemberEntity::getId, Function.identity(), (left, right) -> left));
        for (MchDistributionPayoutEntity payout : payouts) {
            MemberEntity member = memberMap.get(payout.getPromoterMemberId());
            if (member != null) {
                payout.setPromoterNickname(StrUtil.blankToDefault(
                        member.getNickname(), member.getAccount()));
                payout.setPromoterAvatar(member.getAvatar());
            }
        }
    }
}
