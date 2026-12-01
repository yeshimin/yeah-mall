package com.yeshimin.yeahboot.app.domain.vo;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
public class AppMemberDetailVo extends BaseDomain {

    private Long id;
    private String mobile;
    private String account;
    private String nickname;
    private String avatar;
    private Integer gender;
    private LocalDate birthday;
    private Long growthValue;
    private Long levelId;
    private String levelName;
    private Long nextLevelGrowth;
    private String nextLevelName;
    private Long pointsBalance;
    private Long couponCount;
    private Boolean isBirthdayToday;
}
