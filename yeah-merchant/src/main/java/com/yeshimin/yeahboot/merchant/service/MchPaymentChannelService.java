package com.yeshimin.yeahboot.merchant.service;

import cn.hutool.core.util.StrUtil;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.common.enums.PaymentCollectionModeEnum;
import com.yeshimin.yeahboot.data.common.enums.PaymentRouteLevelEnum;
import com.yeshimin.yeahboot.data.domain.dto.PaymentChannelSaveDto;
import com.yeshimin.yeahboot.data.domain.entity.PaymentChannelEntity;
import com.yeshimin.yeahboot.data.domain.entity.ShopEntity;
import com.yeshimin.yeahboot.data.domain.vo.PaymentChannelVo;
import com.yeshimin.yeahboot.data.repository.ShopRepo;
import com.yeshimin.yeahboot.service.PaymentChannelConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 商家支付通道服务
 */
@Service
@RequiredArgsConstructor
public class MchPaymentChannelService {

    private final PermissionService permissionService;
    private final ShopRepo shopRepo;
    private final PaymentChannelConfigService paymentChannelConfigService;

    /**
     * 查询商家级支付配置
     */
    public PaymentChannelVo merchantDetail(Long mchId) {
        return paymentChannelConfigService.detailLatestMerchant(mchId);
    }

    /**
     * 提交商家级支付配置审核
     */
    public PaymentChannelVo saveMerchant(Long mchId, PaymentChannelSaveDto dto) {
        dto.setShopId(0L);
        dto.setAppTarget("platform");
        dto.setCollectionMode(PaymentCollectionModeEnum.SHOP_DIRECT.getValue());
        dto.setRouteLevel(PaymentRouteLevelEnum.MERCHANT.getValue());
        dto.setParentId(null);
        if (StrUtil.isBlank(dto.getChannelName())) {
            dto.setChannelName("商家微信支付");
        }
        PaymentChannelEntity entity = paymentChannelConfigService.saveForReview(
                dto, mchId, PaymentRouteLevelEnum.MERCHANT.getValue());
        return paymentChannelConfigService.detail(entity.getId());
    }

    /**
     * 查询当前店铺独立App支付配置
     */
    public PaymentChannelVo detail(Long mchId, Long shopId) {
        permissionService.checkShop(mchId, shopId);
        ShopEntity shop = shopRepo.getOneById(shopId, "店铺不存在");
        return paymentChannelConfigService.detailLatestShop(shopId, shop.getShopNo());
    }

    /**
     * 提交当前店铺独立App支付配置审核
     */
    public PaymentChannelVo save(Long mchId, PaymentChannelSaveDto dto) {
        permissionService.checkShop(mchId, dto.getShopId());
        ShopEntity shop = shopRepo.getOneById(dto.getShopId(), "店铺不存在");
        dto.setAppTarget(shop.getShopNo());
        dto.setCollectionMode(PaymentCollectionModeEnum.SHOP_DIRECT.getValue());
        dto.setRouteLevel(PaymentRouteLevelEnum.SHOP.getValue());
        if (Boolean.TRUE.equals(dto.getInheritMerchantConfig())) {
            PaymentChannelEntity parent = paymentChannelConfigService.findEnabledMerchantChannel(mchId);
            if (parent == null) {
                throw new BaseException("商家级支付配置尚未审核通过");
            }
            dto.setParentId(parent.getId());
        } else {
            dto.setParentId(null);
        }
        if (StrUtil.isBlank(dto.getChannelName())) {
            dto.setChannelName(shop.getShopName() + "微信支付");
        }
        PaymentChannelEntity entity = paymentChannelConfigService.saveForReview(
                dto, mchId, PaymentRouteLevelEnum.SHOP.getValue());
        return paymentChannelConfigService.detail(entity.getId());
    }
}