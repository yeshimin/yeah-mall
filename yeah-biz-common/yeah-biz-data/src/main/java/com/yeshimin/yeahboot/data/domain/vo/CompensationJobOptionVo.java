package com.yeshimin.yeahboot.data.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 补偿任务下拉选项。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CompensationJobOptionVo {

    /**
     * 任务编码
     */
    private String code;

    /**
     * 任务名称
     */
    private String name;
}
