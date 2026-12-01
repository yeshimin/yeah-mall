package com.yeshimin.yeahboot.data.domain.dto;

import com.yeshimin.yeahboot.common.common.validation.EnumValue;
import com.yeshimin.yeahboot.common.domain.base.BaseQueryDto;
import com.yeshimin.yeahboot.data.common.enums.CompensationJobEnum;
import com.yeshimin.yeahboot.data.common.enums.CompensationLogStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.CompensationLogTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * 补偿日志查询条件。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class CompensationLogQueryDto extends BaseQueryDto {

    /**
     * 任务编码
     */
    @EnumValue(enumClass = CompensationJobEnum.class, message = "补偿任务不正确")
    private String jobCode;

    /**
     * 日志类型
     */
    @EnumValue(enumClass = CompensationLogTypeEnum.class, message = "日志类型不正确")
    private String logType;

    /**
     * 状态
     */
    @EnumValue(enumClass = CompensationLogStatusEnum.class, message = "状态不正确")
    private String status;

    /**
     * 业务类型
     */
    private String bizType;

    /**
     * 业务ID
     */
    private String bizId;

    /**
     * 关键词：说明、业务ID、任务名称
     */
    private String keyword;

    /**
     * 开始时间
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime beginTime;

    /**
     * 结束时间
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;
}
