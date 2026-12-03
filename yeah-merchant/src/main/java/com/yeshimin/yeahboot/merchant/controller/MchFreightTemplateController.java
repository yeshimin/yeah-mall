package com.yeshimin.yeahboot.merchant.controller;

import com.yeshimin.yeahboot.common.controller.base.BaseController;
import com.yeshimin.yeahboot.common.domain.base.R;
import com.yeshimin.yeahboot.data.domain.dto.FreightTemplateSaveDto;
import com.yeshimin.yeahboot.data.domain.vo.FreightTemplateVo;
import com.yeshimin.yeahboot.merchant.service.MchFreightTemplateService;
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
import java.util.List;

@RestController
@RequestMapping("/mch/freightTemplate")
@RequiredArgsConstructor
public class MchFreightTemplateController extends BaseController {

    private final MchFreightTemplateService service;

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public R<List<FreightTemplateVo>> list(@RequestParam Long shopId) {
        return R.ok(service.query(getUserId(), shopId));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/save")
    public R<FreightTemplateVo> save(@Valid @RequestBody FreightTemplateSaveDto dto) {
        return R.ok(service.save(getUserId(), dto));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/setDefault")
    public R<Void> setDefault(@RequestParam Long shopId, @RequestParam Long id) {
        service.setDefault(getUserId(), shopId, id);
        return R.ok();
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/delete")
    public R<Void> delete(@RequestParam Long shopId, @RequestParam Long id) {
        service.delete(getUserId(), shopId, id);
        return R.ok();
    }
}