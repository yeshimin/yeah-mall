package com.yeshimin.yeahboot.data.domain.vo;

import lombok.Data;

/**
 * 补偿监控统计。
 */
@Data
public class CompensationStatsVo {

    /**
     * 今日业务明细总数
     */
    private long todayTotal;

    /**
     * 今日成功数
     */
    private long todaySuccess;

    /**
     * 今日失败数
     */
    private long todayFailed;

    /**
     * 今日已发送告警数
     */
    private long todayAlertSent;

    /**
     * 近24小时待告警失败数
     */
    private long pendingAlerts;

    /**
     * 近24小时失败数
     */
    private long last24hFailed;
}
