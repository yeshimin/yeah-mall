package com.yeshimin.yeahboot.app.domain.dto;

import com.yeshimin.yeahboot.common.common.sensitive.SensitiveData;
import com.yeshimin.yeahboot.common.common.sensitive.SensitiveScene;
import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.NotBlank;

/**
 * 更新密码DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "更新密码DTO")
public class UpdatePasswordDto extends BaseDomain {

    /**
     * 旧密码
     */
    @NotBlank(message = "旧密码不能为空")
    @SensitiveData(scenes = SensitiveScene.LOG)
    @Schema(description = "旧密码")
    private String oldPassword;

    /**
     * 密码
     */
    @NotBlank(message = "密码不能为空")
    @SensitiveData(scenes = SensitiveScene.LOG)
    @Schema(description = "密码")
    private String password;
}
