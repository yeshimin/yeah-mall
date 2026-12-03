package com.yeshimin.yeahboot.app.controller;

import com.yeshimin.yeahboot.app.service.MallAppContextService;
import com.yeshimin.yeahboot.common.common.enums.AuthTerminalEnum;
import com.yeshimin.yeahboot.common.common.utils.ClientIpUtils;
import com.yeshimin.yeahboot.common.controller.base.BaseController;
import com.yeshimin.yeahboot.common.domain.base.R;
import com.yeshimin.yeahboot.data.domain.dto.LegalConsentDto;
import com.yeshimin.yeahboot.service.LegalDocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

@RestController
@RequestMapping("/app/legal")
@RequiredArgsConstructor
public class AppLegalController extends BaseController {

    private final LegalDocumentService legalDocumentService;
    private final MallAppContextService mallAppContextService;

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/consent")
    public R<Void> consent(@Valid @RequestBody LegalConsentDto dto) {
        legalDocumentService.recordConsent(getUserId(), dto,
                mallAppContextService.getAppTarget(), AuthTerminalEnum.APP.getValue(),
                ClientIpUtils.getCurrentClientIp(), null);
        return R.ok();
    }
}