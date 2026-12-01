package com.yeshimin.yeahboot.app.domain.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;

/**
 * 绑定邀请码
 */
@Data
public class DistributionBindDto {

    @NotBlank(message = "邀请码不能为空")
    private String inviteCode;
}
