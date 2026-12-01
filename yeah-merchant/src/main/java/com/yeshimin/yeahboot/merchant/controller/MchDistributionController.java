package com.yeshimin.yeahboot.merchant.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.controller.base.BaseController;
import com.yeshimin.yeahboot.common.domain.base.R;
import com.yeshimin.yeahboot.data.domain.dto.MchDistributionConfigSaveDto;
import com.yeshimin.yeahboot.common.common.enums.SysLogCategoryEnum;
import com.yeshimin.yeahboot.common.common.log.SysLog;
import com.yeshimin.yeahboot.data.domain.dto.MchDistributionProductRateSaveDto;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionCommissionEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionConfigEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPayoutEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionProductRateEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPromoterEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionRelationEntity;
import com.yeshimin.yeahboot.data.domain.entity.ProductSpuEntity;
import com.yeshimin.yeahboot.data.domain.vo.DistributionPayoutGroupVo;
import com.yeshimin.yeahboot.data.domain.vo.DistributionProductRateVo;
import com.yeshimin.yeahboot.data.domain.vo.DistributionStatsVo;
import com.yeshimin.yeahboot.merchant.domain.dto.MchDistributionPayoutConfirmDto;
import com.yeshimin.yeahboot.merchant.domain.dto.MchDistributionPayoutCreateDto;
import com.yeshimin.yeahboot.merchant.domain.dto.MchDistributionPromoterAuditDto;
import com.yeshimin.yeahboot.merchant.domain.dto.MchDistributionPromoterStatusDto;
import com.yeshimin.yeahboot.merchant.service.MchDistributionService;
import com.yeshimin.yeahboot.merchant.service.PermissionService;
import com.yeshimin.yeahboot.service.DistributionExportService;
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
import java.time.LocalDate;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 商家店铺分销
 */
@RestController
@RequestMapping("/mch/distribution")
@RequiredArgsConstructor
public class MchDistributionController extends BaseController {

    private final MchDistributionService service;
    private final DistributionExportService exportService;
    private final PermissionService permissionService;

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/config")
    public R<MchDistributionConfigEntity> config(@RequestParam Long shopId) {
        return R.ok(service.config(super.getUserId(), shopId));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/config")
    public R<MchDistributionConfigEntity> saveConfig(
            @Validated @RequestBody MchDistributionConfigSaveDto dto) {
        return R.ok(service.saveConfig(super.getUserId(), dto));
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/promoters")
    public R<IPage<MchDistributionPromoterEntity>> promoters(
            Page<MchDistributionPromoterEntity> page,
            @RequestParam Long shopId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return R.ok(service.pagePromoters(super.getUserId(), shopId, status, keyword, page));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/promoters/audit")
    public R<MchDistributionPromoterEntity> auditPromoter(
            @Validated @RequestBody MchDistributionPromoterAuditDto dto) {
        return R.ok(service.auditPromoter(super.getUserId(), dto));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/promoters/status")
    public R<MchDistributionPromoterEntity> promoterStatus(
            @Validated @RequestBody MchDistributionPromoterStatusDto dto) {
        return R.ok(service.setPromoterEnabled(super.getUserId(), dto));
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/relations")
    public R<IPage<MchDistributionRelationEntity>> relations(
            Page<MchDistributionRelationEntity> page,
            @RequestParam Long shopId,
            @RequestParam(required = false) Long promoterMemberId,
            @RequestParam(required = false) String keyword) {
        return R.ok(service.pageRelations(
                super.getUserId(), shopId, promoterMemberId, keyword, page));
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/productRates")
    public R<IPage<DistributionProductRateVo>> productRates(
            Page<ProductSpuEntity> page,
            @RequestParam Long shopId,
            @RequestParam(required = false) String keyword) {
        return R.ok(service.pageProductRates(super.getUserId(), shopId, keyword, page));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/productRates")
    public R<MchDistributionProductRateEntity> saveProductRate(
            @Validated @RequestBody MchDistributionProductRateSaveDto dto) {
        return R.ok(service.saveProductRate(super.getUserId(), dto));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/productRates/delete")
    public R<Void> deleteProductRate(@RequestParam Long shopId, @RequestParam Long spuId) {
        service.deleteProductRate(super.getUserId(), shopId, spuId);
        return R.ok();
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/commissions")
    public R<IPage<MchDistributionCommissionEntity>> commissions(
            Page<MchDistributionCommissionEntity> page,
            @RequestParam Long shopId,
            @RequestParam(required = false) Long promoterMemberId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String orderNo) {
        return R.ok(service.pageCommissions(
                super.getUserId(), shopId, promoterMemberId, status, orderNo, page));
    }

    @PreAuthorize("isAuthenticated()")
    @SysLog(value = "导出商家分销佣金", category = SysLogCategoryEnum.DATA)
    @GetMapping("/commissions/export")
    public void exportCommissions(@RequestParam Long shopId,
            @RequestParam(required = false) Long promoterMemberId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            HttpServletResponse response) throws IOException {
        permissionService.checkShop(super.getUserId(), shopId);
        exportService.exportCommissions(response, shopId, promoterMemberId, status, orderNo,
                startDate == null ? null : LocalDate.parse(startDate).atStartOfDay(),
                endDate == null ? null : LocalDate.parse(endDate).atTime(23, 59, 59), false);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/stats")
    public R<DistributionStatsVo> stats(@RequestParam Long shopId) {
        return R.ok(service.stats(super.getUserId(), shopId));
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/payouts/available")
    public R<List<DistributionPayoutGroupVo>> availablePayouts(@RequestParam Long shopId) {
        return R.ok(service.availableGroups(super.getUserId(), shopId));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/payouts")
    public R<MchDistributionPayoutEntity> createPayout(
            @Validated @RequestBody MchDistributionPayoutCreateDto dto) {
        return R.ok(service.createPayout(super.getUserId(), dto));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/payouts/confirm")
    public R<Void> confirmPayout(@Validated @RequestBody MchDistributionPayoutConfirmDto dto) {
        service.confirmPayout(super.getUserId(), dto);
        return R.ok();
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/payouts/cancel")
    public R<Void> cancelPayout(@RequestParam Long shopId, @RequestParam Long id) {
        service.cancelPayout(super.getUserId(), shopId, id);
        return R.ok();
    }

    @PreAuthorize("isAuthenticated()")
    @SysLog(value = "导出商家分销打款", category = SysLogCategoryEnum.DATA)
    @GetMapping("/payouts/export")
    public void exportPayouts(@RequestParam Long shopId,
            @RequestParam(required = false) Long promoterMemberId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            HttpServletResponse response) throws IOException {
        permissionService.checkShop(super.getUserId(), shopId);
        exportService.exportPayouts(response, shopId, promoterMemberId, status,
                startDate == null ? null : LocalDate.parse(startDate).atStartOfDay(),
                endDate == null ? null : LocalDate.parse(endDate).atTime(23, 59, 59), false);
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/payouts")
    public R<IPage<MchDistributionPayoutEntity>> payouts(
            Page<MchDistributionPayoutEntity> page,
            @RequestParam Long shopId,
            @RequestParam(required = false) Long promoterMemberId) {
        return R.ok(service.pagePayouts(super.getUserId(), shopId, promoterMemberId, page));
    }
}
