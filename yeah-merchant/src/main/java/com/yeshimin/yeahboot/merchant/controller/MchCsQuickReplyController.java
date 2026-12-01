package com.yeshimin.yeahboot.merchant.controller;

import com.yeshimin.yeahboot.common.controller.base.BaseController;
import com.yeshimin.yeahboot.common.domain.base.R;
import com.yeshimin.yeahboot.data.domain.entity.CsQuickReplyEntity;
import com.yeshimin.yeahboot.merchant.domain.dto.MchCsQuickReplyDto;
import com.yeshimin.yeahboot.merchant.service.MchCsQuickReplyService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;
import java.util.List;

@RestController
@RequestMapping("/mch/csQuickReply")
@RequiredArgsConstructor
public class MchCsQuickReplyController extends BaseController {

    private final MchCsQuickReplyService service;

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/list")
    public R<List<CsQuickReplyEntity>> list(@RequestParam(required = false) Long shopId,
                                            @RequestParam(required = false) Integer status) {
        return R.ok(service.list(super.getUserId(), shopId, status));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/save")
    public R<CsQuickReplyEntity> save(@Validated @RequestBody MchCsQuickReplyDto dto) {
        return R.ok(service.save(super.getUserId(), dto));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/update")
    public R<CsQuickReplyEntity> update(@Validated @RequestBody MchCsQuickReplyDto dto) {
        return R.ok(service.update(super.getUserId(), dto));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/delete")
    public R<Void> delete(@RequestBody Collection<Long> ids) {
        service.delete(super.getUserId(), ids);
        return R.ok();
    }
}
