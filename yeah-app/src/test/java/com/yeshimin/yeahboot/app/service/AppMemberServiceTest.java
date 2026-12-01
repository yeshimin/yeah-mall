package com.yeshimin.yeahboot.app.service;

import com.yeshimin.yeahboot.app.domain.dto.UpdatePasswordDto;
import com.yeshimin.yeahboot.auth.service.JwtService;
import com.yeshimin.yeahboot.auth.service.TokenService;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.common.service.CacheService;
import com.yeshimin.yeahboot.common.service.PasswordService;
import com.yeshimin.yeahboot.data.domain.entity.MemberEntity;
import com.yeshimin.yeahboot.data.repository.MemberCouponRepo;
import com.yeshimin.yeahboot.data.repository.MemberGrowthLedgerRepo;
import com.yeshimin.yeahboot.data.repository.MemberLevelRepo;
import com.yeshimin.yeahboot.data.repository.MemberPointsAccountRepo;
import com.yeshimin.yeahboot.data.repository.MemberRepo;
import com.yeshimin.yeahboot.service.OrderSnapshotStorageService;
import com.yeshimin.yeahboot.storage.StorageManager;
import com.yeshimin.yeahboot.storage.common.properties.StorageProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppMemberServiceTest {

    @Mock
    private MemberRepo memberRepo;
    @Mock
    private MemberLevelRepo memberLevelRepo;
    @Mock
    private MemberGrowthLedgerRepo memberGrowthLedgerRepo;
    @Mock
    private MemberPointsAccountRepo memberPointsAccountRepo;
    @Mock
    private MemberCouponRepo memberCouponRepo;
    @Mock
    private PasswordService passwordService;
    @Mock
    private TokenService tokenService;
    @Mock
    private StorageProperties storageProperties;
    @Mock
    private StorageManager storageManager;
    @Mock
    private OrderSnapshotStorageService orderSnapshotStorageService;
    @InjectMocks
    private AppMemberService service;

    @Test
    void updatePasswordRejectsWrongOldPasswordWithoutChangingPasswordOrTokens() {
        MemberEntity member = spy(new MemberEntity());
        member.setPassword("encoded-old");
        when(memberRepo.getOneById(7L)).thenReturn(member);
        when(passwordService.validatePassword("wrong-old", "encoded-old")).thenReturn(false);
        UpdatePasswordDto dto = new UpdatePasswordDto();
        dto.setOldPassword("wrong-old");
        dto.setPassword("new-password");

        BaseException exception = assertThrows(BaseException.class, () -> this.service.updatePassword(7L, dto));

        assertEquals("旧密码不正确", exception.getMessage());
        verify(member, never()).updateById();
        verifyNoInteractions(tokenService);
    }

    @Test
    void updatePasswordPersistsNewPasswordAndDeletesExistingTerminalToken() {
        MemberEntity member = spy(new MemberEntity());
        member.setPassword("encoded-old");
        when(memberRepo.getOneById(7L)).thenReturn(member);
        when(passwordService.validatePassword("old-password", "encoded-old")).thenReturn(true);
        when(passwordService.encodePassword("new-password")).thenReturn("encoded-new");
        doReturn(true).when(member).updateById();

        CacheService cacheService = mock(CacheService.class);
        Map<Object, Object> terminals = new HashMap<>();
        terminals.put("app", "1000,9999999999");
        Map<Object, Object> tokens = new HashMap<>();
        tokens.put("1000", "9999999999");
        when(cacheService.getHash("sub:app:user:7:token:term")).thenReturn(terminals);
        when(cacheService.getHash("sub:app:user:7:token:term:app")).thenReturn(tokens);
        TokenService realTokenService = new TokenService(mock(JwtService.class), cacheService);
        AppMemberService realService = new AppMemberService(memberRepo, memberLevelRepo,
                memberGrowthLedgerRepo, memberPointsAccountRepo, memberCouponRepo,
                passwordService, realTokenService, storageProperties, storageManager,
                orderSnapshotStorageService);

        UpdatePasswordDto dto = new UpdatePasswordDto();
        dto.setOldPassword("old-password");
        dto.setPassword("new-password");
        realService.updatePassword(7L, dto);

        assertEquals("encoded-new", member.getPassword());
        verify(cacheService).delete("sub:app:user:7:token:term:app:1000");
        verify(cacheService).delete("sub:app:user:7:token:term:app");
        verify(cacheService).delete("sub:app:user:7:token:term");
    }
}
