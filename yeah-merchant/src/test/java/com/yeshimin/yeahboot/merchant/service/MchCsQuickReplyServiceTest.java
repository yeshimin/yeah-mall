package com.yeshimin.yeahboot.merchant.service;

import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.domain.entity.CsQuickReplyEntity;
import com.yeshimin.yeahboot.data.repository.CsQuickReplyRepo;
import com.yeshimin.yeahboot.merchant.domain.dto.MchCsQuickReplyDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MchCsQuickReplyServiceTest {

    @Mock
    private CsQuickReplyRepo csQuickReplyRepo;
    @Mock
    private PermissionService permissionService;
    @InjectMocks
    private MchCsQuickReplyService service;

    @Test
    void saveUsesAuthenticatedMerchantAndChecksShop() {
        MchCsQuickReplyDto dto = dto(null, 11L);

        CsQuickReplyEntity saved = service.save(1L, dto);

        assertEquals(1L, saved.getMchId().longValue());
        assertEquals(11L, saved.getShopId().longValue());
        assertEquals(0, saved.getSort().intValue());
        verify(permissionService).checkShop(1L, 11L);
        verify(csQuickReplyRepo).save(saved);
    }

    @Test
    void saveRejectsShopOutsideMerchant() {
        doThrow(new RuntimeException("无该店铺权限")).when(permissionService).checkShop(1L, 22L);

        assertThrows(RuntimeException.class, () -> service.save(1L, dto(null, 22L)));

        verify(csQuickReplyRepo, never()).save(any(CsQuickReplyEntity.class));
    }

    @Test
    void updateCannotMoveReplyToAnotherShop() {
        CsQuickReplyEntity existing = reply(10L, 1L, 11L);
        when(csQuickReplyRepo.getById(10L)).thenReturn(existing);
        doThrow(new RuntimeException("店铺ID不一致"))
                .when(permissionService).checkShopId(11L, 22L);

        assertThrows(RuntimeException.class, () -> service.update(1L, dto(10L, 22L)));

        verify(csQuickReplyRepo, never()).updateById(any(CsQuickReplyEntity.class));
    }

    @Test
    void updateRejectsAnotherMerchantBeforeWriting() {
        CsQuickReplyEntity existing = reply(10L, 2L, 22L);
        when(csQuickReplyRepo.getById(10L)).thenReturn(existing);
        doThrow(new RuntimeException("无该商户权限"))
                .when(permissionService).checkMchId(1L, 2L);

        assertThrows(RuntimeException.class, () -> service.update(1L, dto(10L, 22L)));

        verify(csQuickReplyRepo, never()).updateById(any(CsQuickReplyEntity.class));
    }

    @Test
    void deleteRejectsMixedMerchantOwnership() {
        when(csQuickReplyRepo.listByIds(Arrays.asList(10L, 11L)))
                .thenReturn(Arrays.asList(reply(10L, 1L, 11L), reply(11L, 2L, 22L)));

        assertThrows(BaseException.class, () -> service.delete(1L, Arrays.asList(10L, 11L)));

        verify(csQuickReplyRepo, never()).removeByIds(any());
    }

    @Test
    void deleteRejectsMissingOrCrossShopBatchWithoutPartialDelete() {
        when(csQuickReplyRepo.listByIds(Collections.singletonList(10L)))
                .thenReturn(Collections.emptyList());

        assertThrows(BaseException.class, () -> service.delete(1L, Collections.singletonList(10L)));

        verify(csQuickReplyRepo, never()).removeByIds(any());
    }

    private MchCsQuickReplyDto dto(Long id, Long shopId) {
        MchCsQuickReplyDto dto = new MchCsQuickReplyDto();
        dto.setId(id);
        dto.setShopId(shopId);
        dto.setContent(" 您好，请问有什么可以帮您？ ");
        dto.setStatus(1);
        return dto;
    }

    private CsQuickReplyEntity reply(Long id, Long mchId, Long shopId) {
        CsQuickReplyEntity entity = new CsQuickReplyEntity();
        entity.setId(id);
        entity.setMchId(mchId);
        entity.setShopId(shopId);
        entity.setContent("您好");
        entity.setSort(0);
        entity.setStatus(1);
        return entity;
    }
}
