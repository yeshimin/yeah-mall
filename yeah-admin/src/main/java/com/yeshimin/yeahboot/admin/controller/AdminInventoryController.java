package com.yeshimin.yeahboot.admin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yeshimin.yeahboot.common.domain.base.R;
import com.yeshimin.yeahboot.data.domain.dto.InventoryLedgerQueryDto;
import com.yeshimin.yeahboot.data.domain.dto.InventoryNotifyDto;
import com.yeshimin.yeahboot.data.domain.dto.InventoryShopQueryDto;
import com.yeshimin.yeahboot.data.domain.dto.InventorySkuQueryDto;
import com.yeshimin.yeahboot.data.domain.vo.InventoryLedgerVo;
import com.yeshimin.yeahboot.data.domain.vo.InventoryShopSummaryVo;
import com.yeshimin.yeahboot.data.domain.vo.InventorySkuVo;
import com.yeshimin.yeahboot.admin.service.AdminInventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/admin/inventory")
@RequiredArgsConstructor
public class AdminInventoryController {

    private final AdminInventoryService service;

    @PreAuthorize("@pms.hasPermission('mall:inventory:query')")
    @GetMapping("/shops")
    public R<IPage<InventoryShopSummaryVo>> shops(@Valid InventoryShopQueryDto query) {
        return R.ok(service.queryShops(query));
    }

    @PreAuthorize("@pms.hasPermission('mall:inventory:query')")
    @GetMapping("/abnormal")
    public R<IPage<InventoryLedgerVo>> abnormal(@Valid InventoryLedgerQueryDto query) {
        return R.ok(service.queryAbnormal(query));
    }

    @PreAuthorize("@pms.hasPermission('mall:inventory:query')")
    @GetMapping("/skus")
    public R<IPage<InventorySkuVo>> shopSkus(@Valid InventorySkuQueryDto query) {
        return R.ok(service.queryShopSkus(query.getShopId(), query));
    }

    @PreAuthorize("@pms.hasPermission('mall:inventory:notify')")
    @PostMapping("/notify")
    public R<Void> notify(@Validated @RequestBody InventoryNotifyDto dto) {
        service.notifyShop(dto);
        return R.ok();
    }
}
