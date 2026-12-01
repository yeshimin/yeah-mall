package com.yeshimin.yeahboot.merchant.domain.dto;

import com.yeshimin.yeahboot.common.common.sensitive.SensitiveData;
import com.yeshimin.yeahboot.common.common.sensitive.SensitiveScene;
import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import javax.validation.constraints.Size;

/**
 * 商家-更新个人信息-DTO
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MerchantUpdateMineDto extends BaseDomain {

    /**
     * 旧密码（加密）
     */
    @SensitiveData(scenes = SensitiveScene.LOG)
    private String oldPassword;

    /**
     * 新密码（加密）
     */
    @SensitiveData(scenes = SensitiveScene.LOG)
    private String newPassword;

    /**
     * 昵称
     */
    @Size(max = 32, message = "昵称不能超过32个字符")
    private String nickname;

    /**
     * 头像
     */
    private String avatar;
}