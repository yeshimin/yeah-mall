package com.yeshimin.yeahboot.app.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.app.domain.dto.UpdateAvatarDto;
import com.yeshimin.yeahboot.app.domain.dto.UpdatePasswordDto;
import com.yeshimin.yeahboot.app.domain.dto.UpdateProfileDto;
import com.yeshimin.yeahboot.app.domain.vo.AppMemberDetailVo;
import com.yeshimin.yeahboot.auth.service.TokenService;
import com.yeshimin.yeahboot.common.common.enums.AuthSubjectEnum;
import com.yeshimin.yeahboot.common.common.enums.ErrorCodeEnum;
import com.yeshimin.yeahboot.common.common.enums.StorageTypeEnum;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.common.common.utils.YsmUtils;
import com.yeshimin.yeahboot.common.service.PasswordService;
import com.yeshimin.yeahboot.data.domain.entity.MemberEntity;
import com.yeshimin.yeahboot.data.domain.entity.MemberCouponEntity;
import com.yeshimin.yeahboot.data.domain.entity.MemberGrowthLedgerEntity;
import com.yeshimin.yeahboot.data.domain.entity.MemberLevelEntity;
import com.yeshimin.yeahboot.data.domain.entity.MemberPointsAccountEntity;
import com.yeshimin.yeahboot.data.domain.entity.SysStorageEntity;
import com.yeshimin.yeahboot.data.repository.MemberRepo;
import com.yeshimin.yeahboot.data.repository.MemberCouponRepo;
import com.yeshimin.yeahboot.data.repository.MemberGrowthLedgerRepo;
import com.yeshimin.yeahboot.data.repository.MemberLevelRepo;
import com.yeshimin.yeahboot.data.repository.MemberPointsAccountRepo;
import com.yeshimin.yeahboot.service.OrderSnapshotStorageService;
import com.yeshimin.yeahboot.storage.StorageManager;
import com.yeshimin.yeahboot.storage.common.properties.StorageProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class AppMemberService {

    private final MemberRepo memberRepo;
    private final MemberLevelRepo memberLevelRepo;
    private final MemberGrowthLedgerRepo memberGrowthLedgerRepo;
    private final MemberPointsAccountRepo memberPointsAccountRepo;
    private final MemberCouponRepo memberCouponRepo;

    private final PasswordService passwordService;
    private final TokenService tokenService;

    private final StorageProperties storageProperties;
    private final StorageManager storageManager;
    private final OrderSnapshotStorageService orderSnapshotStorageService;

    private String bucket;
    private String path;

    @PostConstruct
    public void init() {
        this.bucket = storageProperties.getBiz().getAvatar().getBucket();
        this.path = storageProperties.getBiz().getAvatar().getPath();
    }

    public AppMemberDetailVo detail(Long userId) {
        MemberEntity member = memberRepo.findOneById(userId);
        AppMemberDetailVo vo = BeanUtil.copyProperties(member, AppMemberDetailVo.class);
        List<MemberLevelEntity> levels = memberLevelRepo.findEnabledOrderBySort();
        levels.sort((left, right) -> Long.compare(
                left.getMinGrowth() == null ? 0L : left.getMinGrowth(),
                right.getMinGrowth() == null ? 0L : right.getMinGrowth()));
        MemberLevelEntity current = levels.stream()
                .filter(level -> Objects.equals(level.getId(), member.getLevelId()))
                .findFirst().orElse(null);
        vo.setLevelName(current == null ? "普通会员" : current.getName());
        MemberLevelEntity next = levels.stream()
                .filter(level -> level.getMinGrowth() != null
                        && level.getMinGrowth() > (member.getGrowthValue() == null ? 0L : member.getGrowthValue()))
                .findFirst().orElse(null);
        vo.setNextLevelName(next == null ? null : next.getName());
        vo.setNextLevelGrowth(next == null ? null : next.getMinGrowth());

        MemberPointsAccountEntity points = memberPointsAccountRepo.lambdaQuery()
                .eq(MemberPointsAccountEntity::getMemberId, userId).one();
        vo.setPointsBalance(points == null || points.getBalance() == null ? 0L : points.getBalance());
        vo.setCouponCount(memberCouponRepo.lambdaQuery()
                .eq(MemberCouponEntity::getMemberId, userId)
                .eq(MemberCouponEntity::getIsUsed, false).count());
        vo.setIsBirthdayToday(this.isBirthdayToday(member.getBirthday()));
        return vo;
    }

    public List<MemberLevelEntity> levels() {
        return memberLevelRepo.findEnabledOrderBySort();
    }

    public IPage<MemberGrowthLedgerEntity> growthLedger(Long userId, Page<MemberGrowthLedgerEntity> page) {
        return memberGrowthLedgerRepo.pageByMemberId(page, userId);
    }

    private boolean isBirthdayToday(LocalDate birthday) {
        if (birthday == null) {
            return false;
        }
        LocalDate today = LocalDate.now();
        if (birthday.getMonthValue() == 2 && birthday.getDayOfMonth() == 29
                && today.getMonthValue() == 2 && today.getDayOfMonth() == 28 && !today.isLeapYear()) {
            return true;
        }
        return birthday.getMonthValue() == today.getMonthValue()
                && birthday.getDayOfMonth() == today.getDayOfMonth();
    }

    /**
     * 更新个人信息
     */
    @Transactional(rollbackFor = Exception.class)
    public MemberEntity updateProfile(Long userId, UpdateProfileDto dto) {
        MemberEntity member = memberRepo.getOneById(userId);

        // 按需更新
        if (StrUtil.isNotBlank(dto.getNickname())) {
            member.setNickname(dto.getNickname());
        }
        if (dto.getGender() != null) {
            member.setGender(dto.getGender());
        }
        if (dto.getBirthday() != null) {
            member.setBirthday(dto.getBirthday());
        }

        // 处理头像
        if (StrUtil.isNotBlank(dto.getAvatar()) && !Objects.equals(dto.getAvatar(), member.getAvatar())) {
            storageManager.markUse(dto.getAvatar());
            orderSnapshotStorageService.releaseIfUnreferenced(member.getAvatar());
            member.setAvatar(dto.getAvatar());
        }

        boolean r = member.updateById();
        log.debug("updateProfile.result：{}", r);

        return member;
    }

    /**
     * 更新头像
     */
    @Transactional(rollbackFor = Exception.class)
    public MemberEntity updateAvatar(Long userId, UpdateAvatarDto dto) {
        MemberEntity member = memberRepo.getOneById(userId);

        MultipartFile file = dto.getFile();

        // 此处存储类型固定为本地存储
        StorageTypeEnum storageType = StorageTypeEnum.LOCAL;
        // 决定bucket，除了local存储方式需要使用this.bucket，其他方式都指定为null
        String bucket = this.bucket;
        // path用日期
        String path = YsmUtils.dateStr();
        // 存储文件
        SysStorageEntity result = storageManager.put(bucket, path, file, storageType, true, true);
        if (!result.getSuccess()) {
            log.info("result: {}", JSON.toJSONString(result));
            throw new BaseException(ErrorCodeEnum.FAIL, "文件存储失败");
        }

        // 按需释放旧图片
        if (StrUtil.isNotBlank(member.getAvatar())) {
            orderSnapshotStorageService.releaseIfUnreferenced(member.getAvatar());
        }

        member.setAvatar(result.getFileKey());
        boolean r = member.updateById();
        log.debug("updateAvatar.result：{}", r);
        return member;
    }

    /**
     * 修改密码
     */
    @Transactional(rollbackFor = Exception.class)
    public void updatePassword(Long userId, UpdatePasswordDto dto) {
        MemberEntity member = memberRepo.getOneById(userId);
        if (StrUtil.isBlank(member.getPassword())
                || !this.passwordService.validatePassword(dto.getOldPassword(), member.getPassword())) {
            throw new BaseException(ErrorCodeEnum.FAIL, "旧密码不正确");
        }

        String encodePassword = this.passwordService.encodePassword(dto.getPassword());
        member.setPassword(encodePassword);
        boolean r = member.updateById();
        log.debug("updatePassword.result：{}", r);
        if (!r) {
            throw new BaseException(ErrorCodeEnum.FAIL, "密码修改失败");
        }
        // 撤销该会员在 App 下所有终端的旧 Token。
        this.tokenService.deleteUserTokens(AuthSubjectEnum.APP.getValue(), String.valueOf(userId));
    }
}
