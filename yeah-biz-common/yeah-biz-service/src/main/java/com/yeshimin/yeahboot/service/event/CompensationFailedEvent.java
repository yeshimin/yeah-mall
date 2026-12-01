package com.yeshimin.yeahboot.service.event;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 补偿任务失败事件。
 */
@Getter
@AllArgsConstructor
public class CompensationFailedEvent {

    /**
     * 补偿日志ID
     */
    private final Long logId;

    /**
     * 任务编码
     */
    private final String jobCode;

    /**
     * 任务名称
     */
    private final String jobName;

    /**
     * 业务类型
     */
    private final String bizType;

    /**
     * 业务ID
     */
    private final String bizId;

    /**
     * 执行说明
     */
    private final String message;

    /**
     * 异常类型
     */
    private final String errorType;

    /**
     * 异常详情
     */
    private final String errorDetail;
}
