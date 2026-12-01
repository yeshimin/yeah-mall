package com.yeshimin.yeahboot.merchant.controller;

import com.yeshimin.yeahboot.common.common.utils.WebContextUtils;
import com.yeshimin.yeahboot.common.controller.base.BaseController;
import com.yeshimin.yeahboot.common.domain.base.R;
import com.yeshimin.yeahboot.data.domain.entity.MerchantEntity;
import com.yeshimin.yeahboot.merchant.domain.dto.MerchantUpdateMineDto;
import com.yeshimin.yeahboot.merchant.domain.vo.MchRoleResTreeNodeVo;
import com.yeshimin.yeahboot.merchant.domain.vo.MerchantMineVo;
import com.yeshimin.yeahboot.merchant.domain.vo.MerchantResourceVo;
import com.yeshimin.yeahboot.merchant.service.MerchantService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 商家表
 */
@RestController
@RequestMapping("/mch/merchant")
@RequiredArgsConstructor
public class MerchantController extends BaseController {

    private final MerchantService service;

    /**
     * 详情
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/detail")
    public R<MerchantEntity> detail() {
        Long userId = WebContextUtils.getUserId();
        return R.ok(service.detail(userId));
    }

    /**
     * mine
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/mine")
    public R<MerchantMineVo> mine() {
        Long userId = WebContextUtils.getUserId();
        return R.ok(service.mine(userId));
    }

    /**
     * mineResource
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/mineResources")
    public R<List<MchRoleResTreeNodeVo>> mineResources() {
        Long userId = WebContextUtils.getUserId();
        return R.ok(service.mineResources(userId));
    }

    /**
     * 更新个人信息
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/updateMine")
    public R<Void> updateMine(@Validated @RequestBody MerchantUpdateMineDto dto) {
        Long userId = WebContextUtils.getUserId();
        service.updateMine(userId, dto);
        return R.ok();
    }
}
