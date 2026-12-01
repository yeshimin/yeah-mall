package com.yeshimin.yeahboot.app.auth;

import com.yeshimin.yeahboot.app.service.MallAppContextService;
import com.yeshimin.yeahboot.auth.service.TerminalAndTokenControlService;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.common.service.CacheService;
import com.yeshimin.yeahboot.common.service.IdService;
import com.yeshimin.yeahboot.common.service.PasswordService;
import com.yeshimin.yeahboot.data.domain.entity.MemberEntity;
import com.yeshimin.yeahboot.data.repository.MemberRepo;
import com.yeshimin.yeahboot.data.service.DynamicConfigService;
import com.yeshimin.yeahboot.mq.MqPublisher;
import com.yeshimin.yeahboot.service.MemberPointsService;
import com.yeshimin.yeahboot.service.ShopDistributionService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppAuthServiceTest {

    @Mock
    private MemberRepo memberRepo;
    @Mock
    private PasswordService passwordService;
    @Mock
    private TerminalAndTokenControlService controlService;
    @Mock
    private DynamicConfigService dynamicConfigService;
    @Mock
    private CacheService cacheService;
    @Mock
    private IdService idService;
    @Mock
    private MqPublisher mqPublisher;
    @Mock
    private MemberPointsService memberPointsService;
    @Mock
    private ShopDistributionService shopDistributionService;
    @Mock
    private MallAppContextService mallAppContextService;
    @InjectMocks
    private AppAuthService service;

    @BeforeEach
    void setUpRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("203.0.113.10");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void clearRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void sendSmsCodeRejectsSameMobileDuringCooldown() {
        when(cacheService.executeLua(anyString(), anyList(), anyList())).thenReturn(1L);
        when(cacheService.setIfAbsent(anyString(), eq("1"), eq(Duration.ofSeconds(60)))).thenReturn(false);

        BaseException exception = assertThrows(BaseException.class,
                () -> this.service.sendSmsCode(smsDto("13800000000")));

        assertEquals("短信发送过于频繁，请60秒后再试", exception.getMessage());
        verify(cacheService, never()).set(anyString(), anyString(), anyLong());
        verifyNoInteractions(mqPublisher, dynamicConfigService);
    }

    @Test
    void sendSmsCodeRejectsIpAndMobileRateLimitBeforeSending() {
        when(cacheService.executeLua(anyString(), anyList(), anyList())).thenReturn(11L);

        BaseException exception = assertThrows(BaseException.class,
                () -> this.service.sendSmsCode(smsDto("13800000000")));

        assertEquals("操作过于频繁，请稍后再试", exception.getMessage());
        verify(cacheService, never()).setIfAbsent(anyString(), anyString(), any(Duration.class));
        verifyNoInteractions(mqPublisher, dynamicConfigService);
    }

    @Test
    void sendSmsCodeRejectsMobileRateLimitEvenWhenIpHasCapacity() {
        when(cacheService.executeLua(anyString(), anyList(), anyList())).thenReturn(1L, 6L);

        BaseException exception = assertThrows(BaseException.class,
                () -> this.service.sendSmsCode(smsDto("13800000000")));

        assertEquals("操作过于频繁，请稍后再试", exception.getMessage());
        verify(cacheService, never()).setIfAbsent(anyString(), anyString(), any(Duration.class));
        verifyNoInteractions(mqPublisher, dynamicConfigService);
    }

    @Test
    void passwordLoginLocksAfterFiveFailures() {
        MemberEntity member = new MemberEntity();
        member.setPassword("encoded-password");
        when(memberRepo.findOneByMobile("13800000000")).thenReturn(member);
        when(passwordService.validatePassword("wrong", "encoded-password")).thenReturn(false);
        Map<String, Long> counters = new HashMap<>();
        when(cacheService.executeLua(anyString(), anyList(), anyList())).thenAnswer(invocation -> {
            List<String> keys = invocation.getArgument(1);
            String key = keys.get(0);
            if (!key.contains(":password:")) {
                return 1L;
            }
            return counters.merge(key, 1L, Long::sum);
        });
        when(cacheService.get(anyString())).thenAnswer(invocation -> {
            String key = invocation.getArgument(0);
            Long value = counters.get(key);
            return value == null ? null : String.valueOf(value);
        });

        for (int attempt = 1; attempt <= 4; attempt++) {
            BaseException exception = assertThrows(BaseException.class,
                    () -> this.service.login(loginDto("wrong")));
            assertEquals("密码不正确", exception.getMessage());
        }
        BaseException exception = assertThrows(BaseException.class,
                () -> this.service.login(loginDto("wrong")));

        assertEquals("密码错误次数过多，请10分钟后再试", exception.getMessage());
        BaseException locked = assertThrows(BaseException.class,
                () -> this.service.login(loginDto("wrong")));
        assertEquals("尝试次数过多，请10分钟后再试", locked.getMessage());
        verify(memberRepo, times(5)).findOneByMobile("13800000000");
        verifyNoInteractions(controlService);
    }

    @Test
    void passwordAccountLockAppliesFromAnotherIp() {
        when(cacheService.executeLua(anyString(), anyList(), anyList())).thenReturn(1L);
        when(cacheService.get(anyString())).thenReturn(null, "5");

        BaseException exception = assertThrows(BaseException.class,
                () -> this.service.login(loginDto("wrong")));

        assertEquals("尝试次数过多，请10分钟后再试", exception.getMessage());
        verifyNoInteractions(memberRepo, passwordService, controlService);
    }

    @Test
    void loginRejectsRequestRateLimitBeforeLookingUpMember() {
        when(cacheService.executeLua(anyString(), anyList(), anyList())).thenReturn(31L);

        BaseException exception = assertThrows(BaseException.class,
                () -> this.service.login(loginDto("wrong")));

        assertEquals("操作过于频繁，请稍后再试", exception.getMessage());
        verifyNoInteractions(memberRepo, passwordService, controlService);
    }

    private SendSmsCodeDto smsDto(String mobile) {
        SendSmsCodeDto dto = new SendSmsCodeDto();
        dto.setMobile(mobile);
        return dto;
    }

    private LoginDto loginDto(String password) {
        LoginDto dto = new LoginDto();
        dto.setMobile("13800000000");
        dto.setPassword(password);
        return dto;
    }
}
