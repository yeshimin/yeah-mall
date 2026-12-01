package com.yeshimin.yeahboot.app.domain.dto;

import lombok.Data;

import javax.validation.constraints.Size;

/**
 * 申请成为店铺推广员
 */
@Data
public class DistributionApplyDto {

    private Long shopId;

    @Size(max = 255, message = "申请备注不能超过255个字符")
    private String remark;
}
