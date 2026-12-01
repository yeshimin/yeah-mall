package com.yeshimin.yeahboot.merchant.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.data.domain.dto.MchDistributionConfigSaveDto;
import com.yeshimin.yeahboot.data.domain.dto.MchDistributionProductRateSaveDto;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionCommissionEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionConfigEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPayoutEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionProductRateEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPromoterEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionRelationEntity;
import com.yeshimin.yeahboot.data.domain.entity.ProductSpuEntity;
import com.yeshimin.yeahboot.data.domain.entity.ShopEntity;
import com.yeshimin.yeahboot.data.domain.vo.DistributionPayoutGroupVo;
import com.yeshimin.yeahboot.data.domain.vo.DistributionProductRateVo;
import com.yeshimin.yeahboot.data.domain.vo.DistributionStatsVo;
import com.yeshimin.yeahboot.data.repository.MchDistributionConfigRepo;
import com.yeshimin.yeahboot.merchant.domain.dto.MchDistributionPayoutConfirmDto;
import com.yeshimin.yeahboot.merchant.domain.dto.MchDistributionPayoutCreateDto;
import com.yeshimin.yeahboot.merchant.domain.dto.MchDistributionPromoterAuditDto;
import com.yeshimin.yeahboot.merchant.domain.dto.MchDistributionPromoterStatusDto;
import com.yeshimin.yeahboot.service.DistributionCommissionService;
import com.yeshimin.yeahboot.service.ShopDistributionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 商家分销服务
 */
@Service
@RequiredArgsConstructor
public class MchDistributionService {

    private final PermissionService permissionService;
    private final ShopDistributionService shopDistributionService;
    private final DistributionCommissionService commissionService;
    private final MchDistributionConfigRepo configRepo;

    public MchDistributionConfigEntity config(Long userId, Long shopId) {
        ShopEntity shop = permissionService.getShop(userId, shopId);
        return shopDistributionService.configOrDefault(shop.getId(), shop.getMchId());
    }

    @Transactional(rollbackFor = Exception.class)
    public MchDistributionConfigEntity saveConfig(Long userId, MchDistributionConfigSaveDto dto) {
        ShopEntity shop = permissionService.getShop(userId, dto.getShopId());
        return shopDistributionService.saveConfig(shop, dto);
    }

    public IPage<MchDistributionPromoterEntity> pagePromoters(
            Long userId, Long shopId, String status, String keyword,
            Page<MchDistributionPromoterEntity> page) {
        ShopEntity shop = permissionService.getShop(userId, shopId);
        return shopDistributionService.pagePromoters(shop.getId(), status, keyword, page);
    }

    public MchDistributionPromoterEntity auditPromoter(
            Long userId, MchDistributionPromoterAuditDto dto) {
        ShopEntity shop = permissionService.getShop(userId, dto.getShopId());
        return shopDistributionService.auditPromoter(
                shop.getId(), dto.getId(), Boolean.TRUE.equals(dto.getApproved()),
                dto.getRemark(), String.valueOf(userId));
    }

    public MchDistributionPromoterEntity setPromoterEnabled(
            Long userId, MchDistributionPromoterStatusDto dto) {
        ShopEntity shop = permissionService.getShop(userId, dto.getShopId());
        return shopDistributionService.setPromoterEnabled(
                shop.getId(), dto.getId(), Boolean.TRUE.equals(dto.getEnabled()));
    }

    public IPage<MchDistributionRelationEntity> pageRelations(
            Long userId, Long shopId, Long promoterMemberId, String keyword,
            Page<MchDistributionRelationEntity> page) {
        ShopEntity shop = permissionService.getShop(userId, shopId);
        return shopDistributionService.pageRelations(shop.getId(), promoterMemberId, keyword, page);
    }

    public IPage<DistributionProductRateVo> pageProductRates(
            Long userId, Long shopId, String keyword, Page<ProductSpuEntity> page) {
        ShopEntity shop = permissionService.getShop(userId, shopId);
        return shopDistributionService.pageProductRates(shop.getId(), keyword, page);
    }

    @Transactional(rollbackFor = Exception.class)
    public MchDistributionProductRateEntity saveProductRate(
            Long userId, MchDistributionProductRateSaveDto dto) {
        ShopEntity shop = permissionService.getShop(userId, dto.getShopId());
        return shopDistributionService.saveProductRate(shop, dto);
    }

    public void deleteProductRate(Long userId, Long shopId, Long spuId) {
        ShopEntity shop = permissionService.getShop(userId, shopId);
        shopDistributionService.deleteProductRate(shop.getId(), spuId);
    }

    public IPage<MchDistributionCommissionEntity> pageCommissions(
            Long userId, Long shopId, Long promoterMemberId, String status, String orderNo,
            Page<MchDistributionCommissionEntity> page) {
        ShopEntity shop = permissionService.getShop(userId, shopId);
        return shopDistributionService.pageCommissions(
                shop.getId(), promoterMemberId, status, orderNo, page);
    }

    public DistributionStatsVo stats(Long userId, Long shopId) {
        ShopEntity shop = permissionService.getShop(userId, shopId);
        return shopDistributionService.merchantStats(shop.getId());
    }

    public List<DistributionPayoutGroupVo> availableGroups(Long userId, Long shopId) {
        ShopEntity shop = permissionService.getShop(userId, shopId);
        return commissionService.availableGroups(shop.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public MchDistributionPayoutEntity createPayout(Long userId, MchDistributionPayoutCreateDto dto) {
        ShopEntity shop = permissionService.getShop(userId, dto.getShopId());
        return commissionService.createPayout(shop.getId(), shop.getMchId(),
                dto.getPromoterMemberId(), dto.getCommissionIds(), dto.getRemark(),
                String.valueOf(userId));
    }

    @Transactional(rollbackFor = Exception.class)
    public void confirmPayout(Long userId, MchDistributionPayoutConfirmDto dto) {
        ShopEntity shop = permissionService.getShop(userId, dto.getShopId());
        commissionService.confirmPayout(shop.getId(), dto.getId(),
                dto.getTransactionNo(), dto.getProof(), dto.getRemark());
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancelPayout(Long userId, Long shopId, Long payoutId) {
        ShopEntity shop = permissionService.getShop(userId, shopId);
        commissionService.cancelPayout(shop.getId(), payoutId);
    }

    public IPage<MchDistributionPayoutEntity> pagePayouts(
            Long userId, Long shopId, Long promoterMemberId,
            Page<MchDistributionPayoutEntity> page) {
        ShopEntity shop = permissionService.getShop(userId, shopId);
        return shopDistributionService.pagePayouts(shop.getId(), promoterMemberId, page);
    }
}
