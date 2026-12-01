package com.yeshimin.yeahboot.admin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.admin.service.AdminCompensationService;
import com.yeshimin.yeahboot.common.domain.base.R;
import com.yeshimin.yeahboot.data.domain.dto.CompensationLogQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.CompensationLogEntity;
import com.yeshimin.yeahboot.data.domain.vo.CompensationJobOptionVo;
import com.yeshimin.yeahboot.data.domain.vo.CompensationStatsVo;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 平台补偿监控。
 */
@RestController
@RequestMapping("/admin/compensation")
@RequiredArgsConstructor
public class AdminCompensationController {

    private final AdminCompensationService service;

    /**
     * 分页查询补偿日志。
     */
    @GetMapping("/query")
    @PreAuthorize("@pms.hasPermission('mall:compensation:query')")
    public R<IPage<CompensationLogEntity>> query(
            Page<CompensationLogEntity> page, @Validated CompensationLogQueryDto query) {
        return R.ok(this.service.query(page, query));
    }

    /**
     * 查询补偿监控统计。
     */
    @GetMapping("/stats")
    @PreAuthorize("@pms.hasPermission('mall:compensation:query')")
    public R<CompensationStatsVo> stats() {
        return R.ok(this.service.stats());
    }

    /**
     * 查询补偿任务下拉选项。
     */
    @GetMapping("/jobOptions")
    @PreAuthorize("@pms.hasPermission('mall:compensation:query')")
    public R<List<CompensationJobOptionVo>> jobOptions() {
        return R.ok(this.service.jobOptions());
    }

    /**
     * 查询补偿日志详情。
     */
    @GetMapping("/detail")
    @PreAuthorize("@pms.hasPermission('mall:compensation:query')")
    public R<CompensationLogEntity> detail(@RequestParam Long id) {
        return R.ok(this.service.detail(id));
    }

    /**
     * 发送测试告警。
     */
    @PostMapping("/testAlert")
    @PreAuthorize("@pms.hasPermission('mall:compensation:query')")
    public R<Void> testAlert() {
        this.service.testAlert();
        return R.ok();
    }
}
