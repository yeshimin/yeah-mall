package com.yeshimin.yeahboot.admin.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionCommissionEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPayoutEntity;
import com.yeshimin.yeahboot.data.domain.vo.AdminDistributionOverviewVo;
import com.yeshimin.yeahboot.service.DistributionCommissionService;
import com.yeshimin.yeahboot.service.DistributionExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 平台分销只读统计服务
 */
@Service
@RequiredArgsConstructor
public class AdminDistributionService {

    private final DistributionCommissionService commissionService;
    private final DistributionExportService exportService;

    public IPage<MchDistributionCommissionEntity> commissions(Long shopId, Long promoterMemberId,
            String status, String orderNo, LocalDateTime start, LocalDateTime end,
            Page<MchDistributionCommissionEntity> page) {
        return exportService.pagePlatformCommissions(shopId, promoterMemberId, status, orderNo, start, end, page);
    }

    public IPage<MchDistributionPayoutEntity> payouts(Long shopId, Long promoterMemberId,
            String status, LocalDateTime start, LocalDateTime end, Page<MchDistributionPayoutEntity> page) {
        return exportService.pagePlatformPayouts(shopId, promoterMemberId, status, start, end, page);
    }

    public void exportCommissions(HttpServletResponse response, Long shopId, Long promoterMemberId,
            String status, String orderNo, LocalDateTime start, LocalDateTime end) throws IOException {
        exportService.exportCommissions(response, shopId, promoterMemberId, status, orderNo, start, end, true);
    }

    public void exportPayouts(HttpServletResponse response, Long shopId, Long promoterMemberId,
            String status, LocalDateTime start, LocalDateTime end) throws IOException {
        exportService.exportPayouts(response, shopId, promoterMemberId, status, start, end, true);
    }

    public AdminDistributionOverviewVo overview(LocalDateTime start, LocalDateTime end) {
        return commissionService.platformOverview(start, end);
    }
}
