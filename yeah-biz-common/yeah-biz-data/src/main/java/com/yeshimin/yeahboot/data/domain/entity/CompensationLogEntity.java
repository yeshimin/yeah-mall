package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.common.domain.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 补偿任务执行日志。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_compensation_log")
public class CompensationLogEntity extends BaseEntity<CompensationLogEntity> {

    /**
     * 日志类型：JOB-任务汇总 ITEM-业务明细
     */
    private String logType;

    /**
     * 任务编码
     */
    private String jobCode;

    /**
     * 任务名称
     */
    private String jobName;

    /**
     * 单次执行ID
     */
    private String runId;

    /**
     * 业务类型
     */
    private String bizType;

    /**
     * 业务ID
     */
    private String bizId;

    /**
     * 状态：SUCCESS-成功 FAILED-失败 SKIPPED-跳过
     */
    private String status;

    /**
     * 执行说明
     */
    private String message;

    /**
     * 异常类型
     */
    private String errorType;

    /**
     * 异常详情
     */
    private String errorDetail;

    /**
     * 耗时毫秒
     */
    private Long costMs;

    /**
     * 告警状态：NONE-未告警 SENT-已发送 SKIPPED-已抑制
     */
    private String alertStatus;

    /**
     * 告警时间
     */
    private LocalDateTime alertTime;
}
