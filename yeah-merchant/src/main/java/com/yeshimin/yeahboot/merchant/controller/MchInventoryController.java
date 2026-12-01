package com.yeshimin.yeahboot.merchant.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yeshimin.yeahboot.common.controller.base.BaseController;
import com.yeshimin.yeahboot.common.domain.base.R;
import com.yeshimin.yeahboot.data.domain.dto.InventoryAdjustDto;
import com.yeshimin.yeahboot.data.domain.dto.InventoryLedgerQueryDto;
import com.yeshimin.yeahboot.data.domain.dto.InventorySkuQueryDto;
import com.yeshimin.yeahboot.data.domain.dto.InventoryStocktakeDto;
import com.yeshimin.yeahboot.data.domain.dto.InventoryWarningThresholdDto;
import com.yeshimin.yeahboot.data.domain.vo.InventoryLedgerVo;
import com.yeshimin.yeahboot.data.domain.vo.InventoryOperationVo;
import com.yeshimin.yeahboot.data.domain.vo.InventorySkuVo;
import com.yeshimin.yeahboot.data.domain.vo.InventoryStatsVo;
import com.yeshimin.yeahboot.merchant.service.MchInventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/mch/inventory")
@RequiredArgsConstructor
public class MchInventoryController extends BaseController {

    private final MchInventoryService service;

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/query")
    public R<IPage<InventorySkuVo>> query(@Valid InventorySkuQueryDto query) {
        return R.ok(service.querySkus(getUserId(), query));
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/stats")
    public R<InventoryStatsVo> stats(@RequestParam Long shopId) {
        return R.ok(service.stats(getUserId(), shopId));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/warningThreshold")
    public R<Void> saveWarningThreshold(@Validated @RequestBody InventoryWarningThresholdDto dto) {
        service.saveWarningThreshold(getUserId(), dto);
        return R.ok();
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/adjust")
    public R<InventoryOperationVo> adjust(@Validated @RequestBody InventoryAdjustDto dto) {
        return R.ok(service.adjust(getUserId(), dto));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/stocktake")
    public R<InventoryOperationVo> stocktake(@Validated @RequestBody InventoryStocktakeDto dto) {
        return R.ok(service.stocktake(getUserId(), dto));
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/ledger")
    public R<IPage<InventoryLedgerVo>> ledger(@Valid InventoryLedgerQueryDto query) {
        return R.ok(service.queryLedger(getUserId(), query));
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/ledger/detail")
    public R<InventoryLedgerVo> ledgerDetail(@RequestParam Long shopId, @RequestParam Long id) {
        return R.ok(service.detail(getUserId(), shopId, id));
    }
}
