package com.yeshimin.yeahboot.app.controller;

import com.yeshimin.yeahboot.app.domain.vo.LegalContentVo;
import com.yeshimin.yeahboot.auth.common.config.security.PublicAccess;
import com.yeshimin.yeahboot.common.common.enums.ErrorCodeEnum;
import com.yeshimin.yeahboot.common.controller.base.BaseController;
import com.yeshimin.yeahboot.common.domain.base.R;
import com.yeshimin.yeahboot.data.domain.entity.LegalDocumentEntity;
import com.yeshimin.yeahboot.service.LegalDocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

/**
 * App 公开内容
 */
@RestController
@RequestMapping("/app/content")
@RequiredArgsConstructor
public class AppContentController extends BaseController {

    private final LegalDocumentService legalDocumentService;

    /**
     * 查询关于我们内容。
     */
    @PublicAccess
    @GetMapping("/about")
    public R<String> about() {
        return R.ok(ErrorCodeEnum.SUCCESS, this.content("ABOUT"));
    }

    /**
     * 查询服务协议、隐私政策与关于我们。
     */
    @PublicAccess
    @GetMapping("/legal")
    public R<LegalContentVo> legal() {
        LegalDocumentEntity agreement = legalDocumentService.current("SERVICE_AGREEMENT");
        LegalDocumentEntity privacy = legalDocumentService.current("PRIVACY_POLICY");
        LegalDocumentEntity about = legalDocumentService.current("ABOUT");
        LegalContentVo result = new LegalContentVo();
        result.setServiceAgreement(this.content(agreement));
        result.setPrivacyPolicy(this.content(privacy));
        result.setAbout(this.content(about));
        if (agreement != null) {
            result.setServiceAgreementVersionId(agreement.getId());
            result.setServiceAgreementVersionNo(agreement.getVersionNo());
        }
        if (privacy != null) {
            result.setPrivacyPolicyVersionId(privacy.getId());
            result.setPrivacyPolicyVersionNo(privacy.getVersionNo());
        }
        if (about != null) {
            result.setAboutVersionId(about.getId());
            result.setAboutVersionNo(about.getVersionNo());
        }
        return R.ok(result);
    }

    private String content(String docType) {
        return this.content(legalDocumentService.current(docType));
    }

    private String content(LegalDocumentEntity document) {
        return Optional.ofNullable(document).map(LegalDocumentEntity::getContent).orElse("");
    }
}
