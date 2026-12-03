package com.yeshimin.yeahboot.admin.controller;

import com.yeshimin.yeahboot.common.controller.base.BaseController;
import com.yeshimin.yeahboot.common.domain.base.R;
import com.yeshimin.yeahboot.data.domain.dto.LegalDocumentSaveDto;
import com.yeshimin.yeahboot.data.domain.entity.LegalDocumentEntity;
import com.yeshimin.yeahboot.service.LegalDocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

@RestController
@RequestMapping("/admin/legalDocument")
@RequiredArgsConstructor
public class AdminLegalDocumentController extends BaseController {

    private final LegalDocumentService legalDocumentService;

    @PreAuthorize("@pms.hasPermission('mall:legal:query')")
    @GetMapping("/list")
    public R<List<LegalDocumentEntity>> list(@RequestParam(required = false) String docType) {
        return R.ok(legalDocumentService.list(docType));
    }

    @PreAuthorize("@pms.hasPermission('mall:legal:query')")
    @GetMapping("/detail")
    public R<LegalDocumentEntity> detail(@RequestParam Long id) {
        return R.ok(legalDocumentService.detail(id));
    }

    @PreAuthorize("@pms.hasPermission('mall:legal:edit')")
    @PostMapping("/save")
    public R<LegalDocumentEntity> save(@Valid @RequestBody LegalDocumentSaveDto dto) {
        return R.ok(dto.getId() == null
                ? legalDocumentService.create(dto) : legalDocumentService.update(dto));
    }

    @PreAuthorize("@pms.hasPermission('mall:legal:publish')")
    @PostMapping("/publish")
    public R<Void> publish(@RequestParam Long id) {
        legalDocumentService.publish(id);
        return R.ok();
    }

    @PreAuthorize("@pms.hasPermission('mall:legal:publish')")
    @PostMapping("/offline")
    public R<Void> offline(@RequestParam Long id) {
        legalDocumentService.offline(id);
        return R.ok();
    }

    @PreAuthorize("@pms.hasPermission('mall:legal:delete')")
    @PostMapping("/delete")
    public R<Void> delete(@RequestParam Long id) {
        legalDocumentService.delete(id);
        return R.ok();
    }
}