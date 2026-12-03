package com.yeshimin.yeahboot.data.repository;

import cn.hutool.core.util.StrUtil;
import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.domain.entity.PaymentChannelEntity;
import com.yeshimin.yeahboot.data.mapper.PaymentChannelMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 支付通道仓储
 */
@Repository
public class PaymentChannelRepo extends BaseRepo<PaymentChannelMapper, PaymentChannelEntity> {

    /**
     * 查询店铺在指定App目标下启用的支付路由
     */
    public PaymentChannelEntity findEnabledRoute(Long shopId, String appTarget) {
        return lambdaQuery()
                .eq(PaymentChannelEntity::getShopId, shopId)
                .eq(PaymentChannelEntity::getRouteLevel, "SHOP")
                .eq(PaymentChannelEntity::getAppTarget, appTarget)
                .eq(PaymentChannelEntity::getReviewStatus, "APPROVED")
                .eq(PaymentChannelEntity::getIsEnabled, true)
                .one();
    }

    public PaymentChannelEntity findEnabledMerchantChannel(Long merchantId) {
        return lambdaQuery()
                .eq(PaymentChannelEntity::getShopId, 0L)
                .eq(PaymentChannelEntity::getRouteLevel, "MERCHANT")
                .eq(PaymentChannelEntity::getMerchantId, merchantId)
                .eq(PaymentChannelEntity::getAppTarget, "platform")
                .eq(PaymentChannelEntity::getReviewStatus, "APPROVED")
                .eq(PaymentChannelEntity::getIsEnabled, true)
                .orderByDesc(PaymentChannelEntity::getId)
                .last("LIMIT 1")
                .one();
    }

    /**
     * 查询平台App可复用的首个启用商家通道
     */
    public PaymentChannelEntity findAnyEnabledMerchantChannel() {
        return lambdaQuery()
                .eq(PaymentChannelEntity::getShopId, 0L)
                .eq(PaymentChannelEntity::getRouteLevel, "MERCHANT")
                .eq(PaymentChannelEntity::getAppTarget, "platform")
                .eq(PaymentChannelEntity::getReviewStatus, "APPROVED")
                .eq(PaymentChannelEntity::getIsEnabled, true)
                .orderByAsc(PaymentChannelEntity::getId)
                .last("LIMIT 1")
                .one();
    }

    /**
     * 查询商家级最近一次提交，包含待审核和驳回记录
     */
    public PaymentChannelEntity findLatestMerchantChannel(Long merchantId, String appTarget) {
        return lambdaQuery()
                .eq(PaymentChannelEntity::getShopId, 0L)
                .eq(PaymentChannelEntity::getRouteLevel, "MERCHANT")
                .eq(PaymentChannelEntity::getMerchantId, merchantId)
                .eq(PaymentChannelEntity::getAppTarget, appTarget)
                .orderByDesc(PaymentChannelEntity::getId)
                .last("LIMIT 1")
                .one();
    }

    /**
     * 查询店铺级最近一次提交，包含待审核和驳回记录
     */
    public PaymentChannelEntity findLatestShopChannel(Long shopId, String appTarget) {
        return lambdaQuery()
                .eq(PaymentChannelEntity::getShopId, shopId)
                .eq(PaymentChannelEntity::getRouteLevel, "SHOP")
                .eq(PaymentChannelEntity::getAppTarget, appTarget)
                .orderByDesc(PaymentChannelEntity::getId)
                .last("LIMIT 1")
                .one();
    }

    public List<PaymentChannelEntity> findReviewList(String reviewStatus) {
        return lambdaQuery()
                .eq(StrUtil.isNotBlank(reviewStatus), PaymentChannelEntity::getReviewStatus, reviewStatus)
                .orderByDesc(PaymentChannelEntity::getUpdateTime)
                .orderByDesc(PaymentChannelEntity::getId)
                .list();
    }

    /**
     * 查询启用的平台主通道
     */
    public PaymentChannelEntity findEnabledPlatformChannel(String collectionMode) {
        return lambdaQuery()
                .eq(PaymentChannelEntity::getShopId, 0L)
                .eq(PaymentChannelEntity::getRouteLevel, "PLATFORM")
                .eq(PaymentChannelEntity::getAppTarget, "platform")
                .eq(PaymentChannelEntity::getCollectionMode, collectionMode)
                .isNull(PaymentChannelEntity::getParentId)
                .eq(PaymentChannelEntity::getReviewStatus, "APPROVED")
                .eq(PaymentChannelEntity::getIsEnabled, true)
                .one();
    }

    /**
     * 判断平台是否已经使用数据库支付通道配置
     */
    public boolean hasPlatformConfiguration() {
        return lambdaQuery()
                .eq(PaymentChannelEntity::getShopId, 0L)
                .eq(PaymentChannelEntity::getRouteLevel, "PLATFORM")
                .eq(PaymentChannelEntity::getAppTarget, "platform")
                .isNull(PaymentChannelEntity::getParentId)
                .count() > 0;
    }

    /**
     * 按通道编码查询
     */
    public PaymentChannelEntity findByChannelCode(String channelCode) {
        return lambdaQuery()
                .eq(PaymentChannelEntity::getChannelCode, channelCode)
                .one();
    }

    /**
     * 查询全部通道
     */
    public List<PaymentChannelEntity> findAll() {
        return lambdaQuery().orderByAsc(PaymentChannelEntity::getShopId)
                .orderByAsc(PaymentChannelEntity::getId).list();
    }

    /**
     * 查询主通道下的全部子路由
     */
    public List<PaymentChannelEntity> findChildren(Long parentId) {
        return lambdaQuery()
                .eq(PaymentChannelEntity::getParentId, parentId)
                .orderByAsc(PaymentChannelEntity::getId)
                .list();
    }

    /**
     * 统计同一店铺与App目标下的通道
     */
    public long countRoute(Long shopId, String appTarget, Long excludeId) {
        return lambdaQuery()
                .eq(PaymentChannelEntity::getShopId, shopId)
                .eq(PaymentChannelEntity::getRouteLevel, "SHOP")
                .eq(PaymentChannelEntity::getAppTarget, appTarget)
                .eq(PaymentChannelEntity::getReviewStatus, "APPROVED")
                .eq(PaymentChannelEntity::getIsEnabled, true)
                .ne(excludeId != null, PaymentChannelEntity::getId, excludeId)
                .count();
    }

    /**
     * 统计同类型平台主通道
     */
    public long countPlatformMaster(String collectionMode, Long excludeId) {
        return lambdaQuery()
                .eq(PaymentChannelEntity::getShopId, 0L)
                .eq(PaymentChannelEntity::getRouteLevel, "PLATFORM")
                .eq(PaymentChannelEntity::getAppTarget, "platform")
                .eq(PaymentChannelEntity::getCollectionMode, collectionMode)
                .isNull(PaymentChannelEntity::getParentId)
                .eq(PaymentChannelEntity::getReviewStatus, "APPROVED")
                .eq(PaymentChannelEntity::getIsEnabled, true)
                .ne(excludeId != null, PaymentChannelEntity::getId, excludeId)
                .count();
    }
}
