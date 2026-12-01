package com.yeshimin.yeahboot.admin.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.data.common.enums.CompensationJobEnum;
import com.yeshimin.yeahboot.data.domain.dto.CompensationLogQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.CompensationLogEntity;
import com.yeshimin.yeahboot.data.domain.vo.CompensationJobOptionVo;
import com.yeshimin.yeahboot.data.domain.vo.CompensationStatsVo;
import com.yeshimin.yeahboot.service.CompensationLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 平台补偿监控。
 */
@Service
@RequiredArgsConstructor
public class AdminCompensationService {

    private final CompensationLogService compensationLogService;

    public IPage<CompensationLogEntity> query(Page<CompensationLogEntity> page, CompensationLogQueryDto dto) {
        return this.compensationLogService.query(page, dto);
    }

    public CompensationStatsVo stats() {
        return this.compensationLogService.stats();
    }

    public List<CompensationJobOptionVo> jobOptions() {
        return this.compensationLogService.jobOptions();
    }

    public CompensationLogEntity detail(Long id) {
        return this.compensationLogService.detail(id);
    }

    /**
     * 生成一条测试失败日志并触发告警，用于验证站内信与实时通知链路。
     */
    public void testAlert() {
        this.compensationLogService.recordFailure(CompensationJobEnum.TEST_ALERT,
                this.compensationLogService.newRunId(),
                "TEST",
                String.valueOf(System.currentTimeMillis()),
                "补偿告警测试",
                new IllegalStateException("TestAlert"),
                0);
    }
}
