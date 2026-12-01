package com.yeshimin.yeahboot.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.data.common.enums.CompensationAlertStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.CompensationJobEnum;
import com.yeshimin.yeahboot.data.common.enums.CompensationLogStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.CompensationLogTypeEnum;
import com.yeshimin.yeahboot.data.domain.dto.CompensationLogQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.CompensationLogEntity;
import com.yeshimin.yeahboot.data.domain.vo.CompensationJobOptionVo;
import com.yeshimin.yeahboot.data.domain.vo.CompensationStatsVo;
import com.yeshimin.yeahboot.data.repository.CompensationLogRepo;
import com.yeshimin.yeahboot.service.event.CompensationFailedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 补偿任务日志服务。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CompensationLogService {

    private static final int MAX_MESSAGE_LENGTH = 500;
    private static final int MAX_ERROR_TYPE_LENGTH = 128;
    private static final int MAX_ERROR_DETAIL_LENGTH = 8000;

    private final CompensationLogRepo compensationLogRepo;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 生成一次任务执行ID。
     */
    public String newRunId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 记录业务明细执行成功。
     */
    public void recordSuccess(CompensationJobEnum job, String runId, String bizType, String bizId,
                              String message, long costMs) {
        try {
            this.doSave(job, runId, CompensationLogTypeEnum.ITEM, bizType, bizId,
                    CompensationLogStatusEnum.SUCCESS, message, null, costMs);
        } catch (Exception e) {
            log.error("补偿成功日志保存失败，jobCode={}, bizType={}, bizId={}",
                    job.getValue(), bizType, bizId, e);
        }
    }

    /**
     * 记录业务明细跳过。
     */
    public void recordSkipped(CompensationJobEnum job, String runId, String bizType, String bizId,
                              String message, long costMs) {
        try {
            this.doSave(job, runId, CompensationLogTypeEnum.ITEM, bizType, bizId,
                    CompensationLogStatusEnum.SKIPPED, message, null, costMs);
        } catch (Exception e) {
            log.error("补偿跳过日志保存失败，jobCode={}, bizType={}, bizId={}",
                    job.getValue(), bizType, bizId, e);
        }
    }

    /**
     * 记录业务明细执行失败，并发布告警事件。
     */
    public void recordFailure(CompensationJobEnum job, String runId, String bizType, String bizId,
                              String message, Throwable error, long costMs) {
        try {
            CompensationLogEntity entity = this.doSave(job, runId, CompensationLogTypeEnum.ITEM,
                    bizType, bizId, CompensationLogStatusEnum.FAILED, message, error, costMs);
            this.eventPublisher.publishEvent(new CompensationFailedEvent(
                    entity.getId(), job.getValue(), job.getDesc(), entity.getBizType(), entity.getBizId(),
                    entity.getMessage(), entity.getErrorType(), entity.getErrorDetail()));
        } catch (Exception e) {
            log.error("补偿失败日志保存失败，jobCode={}, bizType={}, bizId={}",
                    job.getValue(), bizType, bizId, e);
        }
    }

    /**
     * 记录一次任务执行汇总。
     */
    public void recordRun(CompensationJobEnum job, String runId, int total, int success,
                          int failed, int skipped, long costMs) {
        // 空跑不落汇总，避免每分钟任务把日志表刷成心跳表。
        if (total == 0 && failed == 0 && skipped == 0) {
            return;
        }
        String message = String.format("共处理 %d 条，成功 %d 条，失败 %d 条，跳过 %d 条",
                total, success, failed, skipped);
        CompensationLogStatusEnum status = failed > 0
                ? CompensationLogStatusEnum.FAILED : CompensationLogStatusEnum.SUCCESS;
        try {
            this.doSave(job, runId, CompensationLogTypeEnum.JOB, "", "", status, message, null, costMs);
        } catch (Exception e) {
            log.error("补偿任务汇总日志保存失败，jobCode={}, runId={}", job.getValue(), runId, e);
        }
    }

    /**
     * 分页查询补偿日志。
     */
    public IPage<CompensationLogEntity> query(Page<CompensationLogEntity> page, CompensationLogQueryDto dto) {
        return this.compensationLogRepo.query(page, dto);
    }

    /**
     * 查询补偿监控统计。
     */
    public CompensationStatsVo stats() {
        return this.compensationLogRepo.stats();
    }

    /**
     * 查询任务下拉选项。
     */
    public List<CompensationJobOptionVo> jobOptions() {
        return Arrays.stream(CompensationJobEnum.values())
                .map(item -> new CompensationJobOptionVo(item.getValue(), item.getDesc()))
                .collect(Collectors.toList());
    }

    /**
     * 查询补偿日志详情。
     */
    public CompensationLogEntity detail(Long id) {
        return this.compensationLogRepo.getOneById(id, "补偿日志不存在");
    }

    private CompensationLogEntity doSave(CompensationJobEnum job, String runId, CompensationLogTypeEnum logType,
                                         String bizType, String bizId, CompensationLogStatusEnum status,
                                         String message, Throwable error, long costMs) {
        CompensationLogEntity entity = new CompensationLogEntity();
        entity.setLogType(logType.getValue());
        entity.setJobCode(job.getValue());
        entity.setJobName(job.getDesc());
        entity.setRunId(StrUtil.blankToDefault(runId, this.newRunId()));
        entity.setBizType(StrUtil.blankToDefault(bizType, ""));
        entity.setBizId(StrUtil.blankToDefault(bizId, ""));
        entity.setStatus(status.getValue());
        entity.setMessage(this.truncate(message, MAX_MESSAGE_LENGTH));
        entity.setErrorType(error == null
                ? "" : this.truncate(error.getClass().getSimpleName(), MAX_ERROR_TYPE_LENGTH));
        entity.setErrorDetail(error == null
                ? "" : this.truncate(this.stackTrace(error), MAX_ERROR_DETAIL_LENGTH));
        entity.setCostMs(Math.max(costMs, 0));
        entity.setAlertStatus(CompensationAlertStatusEnum.NONE.getValue());
        if (!this.compensationLogRepo.save(entity)) {
            throw new IllegalStateException("补偿日志保存失败");
        }
        return entity;
    }

    private String stackTrace(Throwable error) {
        StringWriter writer = new StringWriter();
        error.printStackTrace(new PrintWriter(writer));
        return writer.toString();
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
