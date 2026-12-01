package com.yeshimin.yeahboot.app.auth;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.yeshimin.yeahboot.app.domain.mq.payload.SmsMqPayload;
import com.yeshimin.yeahboot.app.service.MallAppContextService;
import com.yeshimin.yeahboot.auth.service.TerminalAndTokenControlService;
import com.yeshimin.yeahboot.common.common.consts.CommonConsts;
import com.yeshimin.yeahboot.common.common.utils.ClientIpUtils;
import com.yeshimin.yeahboot.common.common.enums.SysConfigEnum;
import com.yeshimin.yeahboot.common.common.enums.AuthSubjectEnum;
import com.yeshimin.yeahboot.common.common.enums.AuthTerminalEnum;
import com.yeshimin.yeahboot.common.common.enums.ErrorCodeEnum;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.common.service.CacheService;
import com.yeshimin.yeahboot.data.service.DynamicConfigService;
import com.yeshimin.yeahboot.common.service.IdService;
import com.yeshimin.yeahboot.common.service.PasswordService;
import com.yeshimin.yeahboot.data.common.consts.BizConsts;
import com.yeshimin.yeahboot.data.domain.entity.MemberEntity;
import com.yeshimin.yeahboot.data.repository.MemberRepo;
import com.yeshimin.yeahboot.mq.MqMessage;
import com.yeshimin.yeahboot.mq.MqPublisher;
import com.yeshimin.yeahboot.service.MemberPointsService;
import com.yeshimin.yeahboot.service.ShopDistributionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.Objects;

/**
 * 鉴权服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AppAuthService {

    private static final String DEFAULT_SMS_TEST_CODE = "999999";

    private static final long LOGIN_WINDOW_SECONDS = 600;
    private static final int LOGIN_REQUEST_LIMIT = 30;
    private static final int LOGIN_FAILURE_LIMIT = 20;
    private static final int PASSWORD_FAILURE_LIMIT = 5;
    private static final long SMS_WINDOW_SECONDS = 3600;
    private static final int SMS_IP_LIMIT = 10;
    private static final int SMS_MOBILE_LIMIT = 5;
    private static final long SMS_COOLDOWN_SECONDS = 60;

    private static final String RATE_LIMIT_LUA =
            "local count = redis.call('INCR', KEYS[1]); " +
                    "if count == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]); end; " +
                    "return count";

    //    private final AppUserRepo appUserRepo;
    private final MemberRepo memberRepo;

    private final PasswordService passwordService;
    private final TerminalAndTokenControlService controlService;

    private final DynamicConfigService dynamicConfigService;
    private final CacheService cacheService;
    private final IdService idService;

    private final MqPublisher mqPublisher;
    private final MemberPointsService memberPointsService;
    private final ShopDistributionService shopDistributionService;
    private final MallAppContextService mallAppContextService;

    /**
     * 登录
     */
    @Transactional(rollbackFor = Exception.class)
    public LoginVo login(LoginDto loginDto) {
        String mobile = loginDto.getMobile();
        String clientIp = this.getClientIp();
        boolean passwordLogin = StrUtil.isBlank(loginDto.getSmsCode())
                && StrUtil.isNotBlank(loginDto.getPassword());

        this.checkRateLimit(this.loginKey("request", clientIp, mobile),
                LOGIN_REQUEST_LIMIT, LOGIN_WINDOW_SECONDS);
        this.checkLoginLocked(mobile, clientIp, passwordLogin);

        // 查找用户
        MemberEntity member = memberRepo.findOneByMobile(mobile);
        boolean created = false;
        if (member == null) {
            // 用户未找到的情况下，如果是短信验证码登录，则直接创建用户
            if (StrUtil.isNotBlank(loginDto.getSmsCode())) {
                if (this.consumeSmsCode(mobile, loginDto.getSmsCode())) {
                    // 创建用户
                    member = this.createMobileUser(mobile);
                    created = true;
                } else {
                    throw this.loginFailure(mobile, clientIp, false, "短信验证码不匹配");
                }
            } else {
                throw this.loginFailure(mobile, clientIp, passwordLogin, "用户未找到");
            }
        }
        // 用户存在的情况下，直接进行验证
        else {
            // 判断认证方式：短信验证码 或 密码
            if (StrUtil.isNotBlank(loginDto.getSmsCode())) {
                if (!this.consumeSmsCode(mobile, loginDto.getSmsCode())) {
                    throw this.loginFailure(mobile, clientIp, false, "短信验证码不匹配");
                }
            } else if (passwordLogin) {
                if (StrUtil.isBlank(member.getPassword())
                        || !this.passwordService.validatePassword(loginDto.getPassword(), member.getPassword())) {
                    throw this.loginFailure(mobile, clientIp, true, "密码不正确");
                }
            } else {
                throw new BaseException(ErrorCodeEnum.FAIL, "至少选择一种认证方式");
            }
        }
        this.clearLoginFailures(mobile, clientIp);

        // 老会员登录先记录已有邀请关系事件，再处理本次邀请码绑定，避免同一店铺重复计一次登录。
        if (!created) {
            shopDistributionService.recordLoginEvents(member.getId());
        }
        if (StrUtil.isNotBlank(loginDto.getInviteCode())) {
            Long contextShopId = mallAppContextService.isShopMode()
                    ? mallAppContextService.getShopId() : null;
            shopDistributionService.bindRelation(loginDto.getInviteCode(), member.getId(),
                    created ? "register" : "login", contextShopId);
        }

        String userId = String.valueOf(member.getId());
        String subValue = AuthSubjectEnum.APP.getValue();
        String termValue = StrUtil.isNotBlank(loginDto.getTerminal()) ?
                loginDto.getTerminal() : AuthTerminalEnum.APP.getValue();

        String token = controlService.doControl(userId, subValue, termValue);

        LoginVo loginVo = new LoginVo();
        loginVo.setToken(token);
        return loginVo;
    }

    /**
     * 发送短信验证码
     */
    public void sendSmsCode(SendSmsCodeDto dto) {
        String mobile = dto.getMobile();
        String clientIp = this.getClientIp();
        this.checkRateLimit(this.smsKey("ip", clientIp, mobile),
                SMS_IP_LIMIT, SMS_WINDOW_SECONDS);
        this.checkRateLimit(this.smsMobileKey(mobile), SMS_MOBILE_LIMIT, SMS_WINDOW_SECONDS);
        Boolean acquired = this.cacheService.setIfAbsent(this.smsCooldownKey(mobile), "1",
                Duration.ofSeconds(SMS_COOLDOWN_SECONDS));
        if (!Boolean.TRUE.equals(acquired)) {
            throw new BaseException(ErrorCodeEnum.FAIL, "短信发送过于频繁，请60秒后再试");
        }

        // 生成短信验证码
        Integer smsCodeLength = dynamicConfigService.getInteger(SysConfigEnum.GLOBAL_SMS_CODE_LENGTH);
        Integer smsCodeExpSeconds = dynamicConfigService.getInteger(SysConfigEnum.GLOBAL_SMS_CODE_EXP_SECONDS);
        String smsCode = RandomUtil.randomNumbers(smsCodeLength);
        // 生成缓存key
        String key = String.format(CommonConsts.APP_SMS_CODE_KEY, dto.getMobile());
        // 执行缓存；测试模式下仍保留验证码记录，只跳过真实短信发送。
        cacheService.set(key, smsCode, smsCodeExpSeconds);
        if (this.isSmsTestModeEnabled()) {
            log.info("短信测试模式已开启，跳过真实短信发送，mobile：{}", this.maskMobile(dto.getMobile()));
            return;
        }
        // 发送短信（异步）
        this.asyncSendSms(smsCode, dto.getMobile());
    }

    // ================================================================================

    private String getClientIp() {
        String clientIp = ClientIpUtils.getCurrentClientIp();
        return StrUtil.isBlank(clientIp) ? "unknown" : clientIp;
    }

    private String loginKey(String type, String clientIp, String mobile) {
        return "app:auth:login:" + type + ":" + DigestUtil.sha256Hex(clientIp)
                + ":" + DigestUtil.sha256Hex(mobile);
    }

    private String loginAccountKey(String type, String mobile) {
        return "app:auth:login:" + type + ":account:" + DigestUtil.sha256Hex(mobile);
    }

    private String smsKey(String type, String clientIp, String mobile) {
        return "app:auth:sms:" + type + ":" + DigestUtil.sha256Hex(clientIp)
                + ":" + DigestUtil.sha256Hex(mobile);
    }

    private String smsMobileKey(String mobile) {
        return "app:auth:sms:mobile:" + DigestUtil.sha256Hex(mobile);
    }

    private String smsCooldownKey(String mobile) {
        return "app:auth:sms:cooldown:" + DigestUtil.sha256Hex(mobile);
    }

    private void checkRateLimit(String key, int limit, long windowSeconds) {
        Long count = this.cacheService.executeLua(RATE_LIMIT_LUA,
                Collections.singletonList(key), Arrays.asList(String.valueOf(windowSeconds)));
        if (count == null) {
            throw new BaseException(ErrorCodeEnum.FAIL, "安全服务暂不可用，请稍后再试");
        }
        if (count > limit) {
            throw new BaseException(ErrorCodeEnum.FAIL, "操作过于频繁，请稍后再试");
        }
    }

    private void checkLoginLocked(String mobile, String clientIp, boolean passwordLogin) {
        if (this.isLoginCounterLocked("failure", clientIp, mobile)
                || (passwordLogin && this.isLoginCounterLocked("password", clientIp, mobile))) {
            throw new BaseException(ErrorCodeEnum.FAIL, "尝试次数过多，请10分钟后再试");
        }
    }

    private boolean isLoginCounterLocked(String type, String clientIp, String mobile) {
        int limit = "password".equals(type) ? PASSWORD_FAILURE_LIMIT : LOGIN_FAILURE_LIMIT;
        return this.isCounterAtLeast(this.loginKey(type, clientIp, mobile), limit)
                || this.isCounterAtLeast(this.loginAccountKey(type, mobile), limit);
    }

    private boolean isCounterAtLeast(String key, int limit) {
        String value = this.cacheService.get(key);
        if (StrUtil.isBlank(value)) {
            return false;
        }
        try {
            return Long.parseLong(value) >= limit;
        } catch (NumberFormatException e) {
            // 计数键内容异常时按已锁定处理，避免绕过安全限制。
            return true;
        }
    }

    private BaseException loginFailure(String mobile, String clientIp, boolean passwordFailure, String message) {
        long loginCount = this.incrementFailure(this.loginKey("failure", clientIp, mobile),
                LOGIN_WINDOW_SECONDS);
        long accountCount = this.incrementFailure(this.loginAccountKey("failure", mobile),
                LOGIN_WINDOW_SECONDS);
        if (loginCount >= LOGIN_FAILURE_LIMIT || accountCount >= LOGIN_FAILURE_LIMIT) {
            return new BaseException(ErrorCodeEnum.FAIL, "尝试次数过多，请10分钟后再试");
        }
        if (passwordFailure) {
            long passwordIpCount = this.incrementFailure(this.loginKey("password", clientIp, mobile),
                    LOGIN_WINDOW_SECONDS);
            long passwordAccountCount = this.incrementFailure(this.loginAccountKey("password", mobile),
                    LOGIN_WINDOW_SECONDS);
            if (passwordIpCount >= PASSWORD_FAILURE_LIMIT || passwordAccountCount >= PASSWORD_FAILURE_LIMIT) {
                return new BaseException(ErrorCodeEnum.FAIL, "密码错误次数过多，请10分钟后再试");
            }
        }
        return new BaseException(ErrorCodeEnum.FAIL, message);
    }

    private long incrementFailure(String key, long windowSeconds) {
        Long count = this.cacheService.executeLua(RATE_LIMIT_LUA,
                Collections.singletonList(key), Arrays.asList(String.valueOf(windowSeconds)));
        if (count == null) {
            throw new BaseException(ErrorCodeEnum.FAIL, "安全服务暂不可用，请稍后再试");
        }
        return count;
    }

    private void clearLoginFailures(String mobile, String clientIp) {
        this.cacheService.delete(
                this.loginKey("failure", clientIp, mobile),
                this.loginAccountKey("failure", mobile),
                this.loginKey("password", clientIp, mobile),
                this.loginAccountKey("password", mobile));
    }

    /**
     * 异步发送短信验证码
     */
    private void asyncSendSms(String smsCode, String mobile) {
        MqMessage message = new MqMessage();
        message.setTopic(BizConsts.LOGIN_SMS_CODE_TOPIC);
        message.setPayload(SmsMqPayload.of(smsCode, mobile).toJsonString());
        mqPublisher.publish(message);
    }

    /**
     * 消费短信验证码
     * 如果成功，则删除缓存
     */
    private boolean consumeSmsCode(String mobile, String smsCode) {
        // 测试模式默认关闭，需在系统参数中显式开启。
        if (this.isSmsTestModeEnabled() && Objects.equals(this.getSmsTestCode(), StrUtil.trim(smsCode))) {
            return true;
        }
        String key = String.format(CommonConsts.APP_SMS_CODE_KEY, mobile);
        String code = cacheService.get(key);
        if (StrUtil.isNotBlank(code) && Objects.equals(code, smsCode)) {
            cacheService.delete(key);
            return true;
        }
        return false;
    }

    /**
     * 是否启用App短信测试模式。
     */
    private boolean isSmsTestModeEnabled() {
        return Boolean.TRUE.equals(
                this.dynamicConfigService.getBoolean(SysConfigEnum.APP_SMS_TEST_CODE_ENABLED));
    }

    /**
     * 获取测试模式固定验证码。
     */
    private String getSmsTestCode() {
        String testCode = this.dynamicConfigService.getString(SysConfigEnum.APP_SMS_TEST_CODE_VALUE);
        return StrUtil.isBlank(testCode) ? DEFAULT_SMS_TEST_CODE : testCode.trim();
    }

    /**
     * 手机号脱敏，避免测试模式日志泄露完整号码。
     */
    private String maskMobile(String mobile) {
        if (StrUtil.isBlank(mobile) || mobile.length() < 7) {
            return "******";
        }
        return mobile.substring(0, 3) + "****" + mobile.substring(mobile.length() - 4);
    }

    /**
     * 创建手机用户
     */
    private MemberEntity createMobileUser(String mobile) {
        MemberEntity user = new MemberEntity();
        user.setMobile(mobile);
        user.setAccount(idService.nextEncodedId());
        boolean r;
        try {
            r = user.insert();
        } catch (DuplicateKeyException e) {
            // 数据库唯一索引兜底并发注册，手机号始终只对应一个会员主账号。
            MemberEntity existing = memberRepo.findOneByMobile(mobile);
            if (existing != null) {
                return existing;
            }
            throw e;
        }
        log.debug("createMobileUser.result: {}, user: {}", r, user);
        // 注册成功后立即按当前启用的注册规则发放积分，记账服务以会员ID幂等。
        memberPointsService.grantForRegister(user.getId());
        return user;
    }
}
