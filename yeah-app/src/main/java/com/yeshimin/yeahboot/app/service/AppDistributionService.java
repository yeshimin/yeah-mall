package com.yeshimin.yeahboot.app.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.app.domain.dto.DistributionApplyDto;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionCommissionEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPayoutEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPromoterEntity;
import com.yeshimin.yeahboot.data.domain.entity.ShopEntity;
import com.yeshimin.yeahboot.data.domain.vo.DistributionCenterVo;
import com.yeshimin.yeahboot.data.domain.vo.DistributionMyShopVo;
import com.yeshimin.yeahboot.data.domain.vo.DistributionTeamMemberVo;
import com.yeshimin.yeahboot.data.repository.ShopRepo;
import com.yeshimin.yeahboot.service.ShopDistributionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * App 店铺分销服务
 */
@Service
@RequiredArgsConstructor
public class AppDistributionService {

    private final MallAppContextService mallAppContextService;
    private final ShopRepo shopRepo;
    private final ShopDistributionService shopDistributionService;

    /**
     * 解析当前操作的店铺：单店模式固定当前店铺，多店模式必须显式传店铺
     */
    public Long resolveShopId(Long shopId) {
        if (mallAppContextService.isShopMode()) {
            Long currentShopId = mallAppContextService.getShopId();
            if (shopId != null && !currentShopId.equals(shopId)) {
                throw new BaseException("当前商城不可访问该店铺数据");
            }
            return currentShopId;
        }
        if (shopId == null) {
            throw new BaseException("请选择店铺");
        }
        mallAppContextService.checkShopVisible(shopId);
        return shopId;
    }

    public DistributionCenterVo center(Long memberId, Long shopId) {
        return shopDistributionService.center(this.resolveShopId(shopId), memberId);
    }

    /**
     * 我推广的店铺列表：团队与佣金按店铺严格隔离，过滤当前 App 不可见的店铺
     */
    public List<DistributionMyShopVo> myShops(Long memberId) {
        List<MchDistributionPromoterEntity> promoters =
                shopDistributionService.listPromotersByMember(memberId);
        if (promoters.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> visibleShopIds = mallAppContextService.queryVisibleShopIds();
        List<DistributionMyShopVo> result = new ArrayList<>();
        for (MchDistributionPromoterEntity promoter : promoters) {
            Long shopId = promoter.getShopId();
            if (!visibleShopIds.contains(shopId)) {
                continue;
            }
            ShopEntity shop = shopRepo.getOneById(shopId, "店铺不存在");
            DistributionCenterVo center = shopDistributionService.center(shopId, memberId);
            DistributionMyShopVo vo = new DistributionMyShopVo();
            vo.setShopId(shopId);
            vo.setShopName(shop.getShopName());
            vo.setShopLogo(shop.getShopLogo());
            vo.setPromoterStatus(promoter.getStatus());
            vo.setInviteCode(center.getInviteCode());
            vo.setTotalCommission(center.getTotalCommission());
            vo.setAvailableCommission(center.getAvailableCommission());
            result.add(vo);
        }
        return result;
    }

    @Transactional(rollbackFor = Exception.class)
    public MchDistributionPromoterEntity apply(Long memberId, DistributionApplyDto dto) {
        Long shopId = this.resolveShopId(dto.getShopId());
        ShopEntity shop = shopRepo.getOneById(shopId, "店铺不存在");
        return shopDistributionService.applyPromoter(shop, memberId, dto.getRemark());
    }

    public boolean bind(Long memberId, String inviteCode) {
        return shopDistributionService.bindRelation(
                inviteCode, memberId, "login", this.currentShopScope());
    }

    public void visit(String inviteCode, Long memberId) {
        shopDistributionService.recordVisitEvent(inviteCode, memberId, this.currentShopScope());
    }

    public List<DistributionTeamMemberVo> team(Long memberId, Long shopId, Integer level) {
        return shopDistributionService.team(this.resolveShopId(shopId), memberId, level);
    }

    public IPage<MchDistributionCommissionEntity> commissions(
            Long memberId, Long shopId, String status, Page<MchDistributionCommissionEntity> page) {
        return shopDistributionService.pageCommissions(
                this.resolveShopId(shopId), memberId, status, null, page);
    }

    public IPage<MchDistributionPayoutEntity> payouts(
            Long memberId, Long shopId, Page<MchDistributionPayoutEntity> page) {
        return shopDistributionService.pagePayouts(
                this.resolveShopId(shopId), memberId, page);
    }

    private Long currentShopScope() {
        return mallAppContextService.isShopMode() ? mallAppContextService.getShopId() : null;
    }
}
