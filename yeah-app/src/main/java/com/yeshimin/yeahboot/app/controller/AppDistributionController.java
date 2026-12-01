package com.yeshimin.yeahboot.app.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.app.domain.dto.DistributionApplyDto;
import com.yeshimin.yeahboot.app.domain.dto.DistributionBindDto;
import com.yeshimin.yeahboot.app.service.AppDistributionService;
import com.yeshimin.yeahboot.auth.common.config.security.PublicAccess;
import com.yeshimin.yeahboot.common.common.utils.WebContextUtils;
import com.yeshimin.yeahboot.common.controller.base.BaseController;
import com.yeshimin.yeahboot.common.domain.base.R;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionCommissionEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPayoutEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPromoterEntity;
import com.yeshimin.yeahboot.data.domain.vo.DistributionCenterVo;
import com.yeshimin.yeahboot.data.domain.vo.DistributionMyShopVo;
import com.yeshimin.yeahboot.data.domain.vo.DistributionTeamMemberVo;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * App 店铺分销
 */
@RestController
@RequestMapping("/app/distribution")
@RequiredArgsConstructor
public class AppDistributionController extends BaseController {

    private final AppDistributionService service;

    /**
     * 推广中心概览。
     * 匿名可访问：仅返回店铺级配置（是否开启分销等），供店铺页渲染入口；
     * 携带登录态时额外返回推广员状态、邀请码与佣金数据。
     */
    @PublicAccess(authOnDemand = true)
    @GetMapping("/center")
    public R<DistributionCenterVo> center(@RequestParam(required = false) Long shopId) {
        return R.ok(service.center(WebContextUtils.getUserId(), shopId));
    }

    /**
     * 我推广的店铺列表（一个会员可同时是多家店铺推广员，数据按店铺隔离）
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/myShops")
    public R<List<DistributionMyShopVo>> myShops() {
        return R.ok(service.myShops(WebContextUtils.getUserId()));
    }

    /**
     * 申请成为店铺推广员
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/apply")
    public R<MchDistributionPromoterEntity> apply(@Validated @RequestBody DistributionApplyDto dto) {
        return R.ok(service.apply(WebContextUtils.getUserId(), dto));
    }

    /**
     * 绑定邀请码
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/bind")
    public R<Boolean> bind(@Validated @RequestBody DistributionBindDto dto) {
        return R.ok(service.bind(WebContextUtils.getUserId(), dto.getInviteCode()));
    }

    /**
     * 记录邀请访问
     */
    @PostMapping("/visit")
    public R<Void> visit(@RequestBody DistributionBindDto dto) {
        service.visit(dto.getInviteCode(), WebContextUtils.getUserId());
        return R.ok();
    }

    /**
     * 我的团队
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/team")
    public R<List<DistributionTeamMemberVo>> team(@RequestParam(required = false) Long shopId,
                                                  @RequestParam(required = false) Integer level) {
        return R.ok(service.team(WebContextUtils.getUserId(), shopId, level));
    }

    /**
     * 我的佣金
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/commissions")
    public R<IPage<MchDistributionCommissionEntity>> commissions(
            Page<MchDistributionCommissionEntity> page,
            @RequestParam(required = false) Long shopId,
            @RequestParam(required = false) String status) {
        return R.ok(service.commissions(WebContextUtils.getUserId(), shopId, status, page));
    }

    /**
     * 我的打款记录
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/payouts")
    public R<IPage<MchDistributionPayoutEntity>> payouts(
            Page<MchDistributionPayoutEntity> page,
            @RequestParam(required = false) Long shopId) {
        return R.ok(service.payouts(WebContextUtils.getUserId(), shopId, page));
    }
}
