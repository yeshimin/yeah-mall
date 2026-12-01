package com.yeshimin.yeahboot.admin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.admin.service.AdminDistributionService;
import com.yeshimin.yeahboot.common.common.enums.SysLogCategoryEnum;
import com.yeshimin.yeahboot.common.common.log.SysLog;
import com.yeshimin.yeahboot.common.domain.base.R;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionCommissionEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPayoutEntity;
import com.yeshimin.yeahboot.data.domain.vo.AdminDistributionOverviewVo;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 平台分销总览及佣金、打款只读明细。 */
@RestController
@RequestMapping("/admin/distribution")
@RequiredArgsConstructor
public class AdminDistributionController {

    private final AdminDistributionService service;

    @PreAuthorize("@pms.hasPermission('admin:distribution:query')")
    @GetMapping("/overview")
    public R<AdminDistributionOverviewVo> overview(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return R.ok(service.overview(start(startDate), end(endDate)));
    }

    @PreAuthorize("@pms.hasPermission('admin:distribution:query')")
    @GetMapping("/commissions")
    public R<IPage<MchDistributionCommissionEntity>> commissions(
            Page<MchDistributionCommissionEntity> page,
            @RequestParam(required = false) Long shopId,
            @RequestParam(required = false) Long promoterMemberId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return R.ok(service.commissions(shopId, promoterMemberId, status, orderNo, start(startDate), end(endDate), page));
    }

    @PreAuthorize("@pms.hasPermission('admin:distribution:query')")
    @GetMapping("/payouts")
    public R<IPage<MchDistributionPayoutEntity>> payouts(
            Page<MchDistributionPayoutEntity> page,
            @RequestParam(required = false) Long shopId,
            @RequestParam(required = false) Long promoterMemberId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {
        return R.ok(service.payouts(shopId, promoterMemberId, status, start(startDate), end(endDate), page));
    }

    @PreAuthorize("@pms.hasPermission('mall:distribution:export')")
    @SysLog(value = "导出平台分销佣金", category = SysLogCategoryEnum.DATA)
    @GetMapping("/commissions/export")
    public void exportCommissions(
            @RequestParam(required = false) Long shopId,
            @RequestParam(required = false) Long promoterMemberId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String orderNo,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            HttpServletResponse response) throws IOException {
        service.exportCommissions(response, shopId, promoterMemberId, status, orderNo, start(startDate), end(endDate));
    }

    @PreAuthorize("@pms.hasPermission('mall:distribution:export')")
    @SysLog(value = "导出平台分销打款", category = SysLogCategoryEnum.DATA)
    @GetMapping("/payouts/export")
    public void exportPayouts(
            @RequestParam(required = false) Long shopId,
            @RequestParam(required = false) Long promoterMemberId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            HttpServletResponse response) throws IOException {
        service.exportPayouts(response, shopId, promoterMemberId, status, start(startDate), end(endDate));
    }

    private LocalDateTime start(String value) {
        return value == null ? null : LocalDate.parse(value).atStartOfDay();
    }

    private LocalDateTime end(String value) {
        return value == null ? null : LocalDate.parse(value).atTime(23, 59, 59);
    }
}
