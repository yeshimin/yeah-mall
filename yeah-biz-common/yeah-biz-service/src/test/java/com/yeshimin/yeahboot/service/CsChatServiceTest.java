package com.yeshimin.yeahboot.service;

import com.yeshimin.yeahboot.common.common.enums.AuthSubjectEnum;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.common.enums.CsMsgDirectionEnum;
import com.yeshimin.yeahboot.data.common.enums.CsMsgTypeEnum;
import com.yeshimin.yeahboot.data.domain.dto.CsConversationReadDto;
import com.yeshimin.yeahboot.data.domain.entity.CsConversationEntity;
import com.yeshimin.yeahboot.data.domain.entity.CsMessageEntity;
import com.yeshimin.yeahboot.data.repository.CsConversationRepo;
import com.yeshimin.yeahboot.data.repository.CsMessageRepo;
import com.yeshimin.yeahboot.storage.StorageManager;
import com.yeshimin.yeahboot.ws.command.MsgCommand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CsChatServiceTest {

    @Mock
    private CsConversationRepo csConversationRepo;
    @Mock
    private CsMessageRepo csMessageRepo;
    @Mock
    private CsRealtimeService realtimeService;
    @Mock
    private ValidateService validateService;
    @Mock
    private StorageManager storageManager;
    @InjectMocks
    private CsChatService service;

    private CsConversationEntity conversation;
    private long nextMessageId;

    @BeforeEach
    void setUp() {
        conversation = new CsConversationEntity();
        conversation.setId(100L);
        conversation.setMchId(200L);
        conversation.setShopId(201L);
        conversation.setMemberId(300L);
        conversation.setMemberUnreadCount(0);
        conversation.setMchUnreadCount(0);
        conversation.setMemberLastReadMessageId(100L);
        nextMessageId = 1000L;

        lenient().when(csConversationRepo.getOneByIdForUpdate(100L)).thenReturn(conversation);
        lenient().when(csConversationRepo.updateLastMessage(eq(conversation), anyString(), any()))
                .thenAnswer(invocation -> conversation);
        lenient().when(csMessageRepo.createOne(eq(conversation), anyInt(), anyLong(), anyLong(),
                anyString(), anyInt(), any())).thenAnswer(invocation -> {
                    CsMessageEntity message = new CsMessageEntity();
                    message.setId(nextMessageId++);
                    message.setConversationId(conversation.getId());
                    message.setCreateTime(LocalDateTime.now());
                    return message;
                });
        lenient().doAnswer(invocation -> {
            conversation.setMchUnreadCount(conversation.getMchUnreadCount() + 1);
            return null;
        }).when(csConversationRepo).incrementMchUnread(100L);
        lenient().doAnswer(invocation -> {
            conversation.setMemberUnreadCount(conversation.getMemberUnreadCount() + 1);
            return null;
        }).when(csConversationRepo).incrementMemberUnread(100L);
    }

    @Test
    void memberSendIncrementsOnlyMerchantUnread() {
        service.handleMsgMem2Mch(command("member-client-1"), "300");

        assertEquals(0, conversation.getMemberUnreadCount().intValue());
        assertEquals(1, conversation.getMchUnreadCount().intValue());
        verify(csConversationRepo).incrementMchUnread(100L);
        verify(csConversationRepo, never()).incrementMemberUnread(anyLong());
        verify(realtimeService).publishAfterCommit(anyString(),
                eq(AuthSubjectEnum.MERCHANT.getValue()), eq("200"));
    }

    @Test
    void merchantSendIncrementsOnlyMemberUnread() {
        service.handleMsgMch2Mem(command("merchant-client-1"), "200");

        assertEquals(1, conversation.getMemberUnreadCount().intValue());
        assertEquals(0, conversation.getMchUnreadCount().intValue());
        verify(csConversationRepo).incrementMemberUnread(100L);
        verify(csConversationRepo, never()).incrementMchUnread(anyLong());
        verify(realtimeService).publishAfterCommit(anyString(),
                eq(AuthSubjectEnum.APP.getValue()), eq("300"));
    }

    @Test
    void staleReadIsPassedToGreatestCursorUpdateWithoutRollingBack() {
        CsMessageEntity readMessage = new CsMessageEntity();
        readMessage.setId(90L);
        readMessage.setConversationId(100L);
        when(csMessageRepo.getOneById(90L, "消息不存在")).thenReturn(readMessage);

        service.markMemberRead(300L, readDto(90L));

        // 服务层取较大游标，仓储SQL再用GREATEST兜底，旧游标不会覆盖100。
        verify(csConversationRepo).markMemberRead(100L, 100L);
        assertEquals(100L, conversation.getMemberLastReadMessageId().longValue());
    }

    @Test
    void merchantReadUsesMerchantCursor() {
        CsMessageEntity readMessage = new CsMessageEntity();
        readMessage.setId(1010L);
        readMessage.setConversationId(100L);
        when(csMessageRepo.getOneById(1010L, "消息不存在")).thenReturn(readMessage);

        service.markMchRead(200L, readDto(1010L));

        verify(csConversationRepo).markMchRead(100L, 1010L);
        verify(csConversationRepo, never()).markMemberRead(anyLong(), anyLong());
    }

    @Test
    void duplicateClientMessageDoesNotWriteOrPushAgain() {
        CsMessageEntity existing = new CsMessageEntity();
        existing.setId(555L);
        existing.setCreateTime(LocalDateTime.now());
        when(csMessageRepo.findOneByClientMsgId(100L, CsMsgDirectionEnum.MEM2MCH.getIntValue(), "same-client-id"))
                .thenReturn(existing);

        service.handleMsgMem2Mch(command("same-client-id"), "300");

        verify(csMessageRepo, never()).createOne(any(), anyInt(), anyLong(), anyLong(), anyString(), anyInt(), any());
        verify(csConversationRepo, never()).incrementMchUnread(anyLong());
        verify(realtimeService, never()).publishAfterCommit(anyString(), anyString(), anyString());
    }

    @Test
    void unauthorizedMemberAndMerchantSendsAreRejected() {
        assertThrows(BaseException.class, () -> service.handleMsgMem2Mch(command("x"), "999"));
        assertThrows(BaseException.class, () -> service.handleMsgMch2Mem(command("x"), "999"));

        verify(csMessageRepo, never()).createOne(any(), anyInt(), anyLong(), anyLong(), anyString(), anyInt(), any());
        verify(csConversationRepo, never()).incrementMchUnread(anyLong());
        verify(csConversationRepo, never()).incrementMemberUnread(anyLong());
    }

    @Test
    void unauthorizedReadsAndForeignConversationMessageAreRejected() {
        assertThrows(BaseException.class, () -> service.markMemberRead(999L, readDto(90L)));
        assertThrows(BaseException.class, () -> service.markMchRead(999L, readDto(90L)));

        CsMessageEntity foreign = new CsMessageEntity();
        foreign.setId(90L);
        foreign.setConversationId(999L);
        when(csMessageRepo.getOneById(90L, "消息不存在")).thenReturn(foreign);
        assertThrows(BaseException.class, () -> service.markMemberRead(300L, readDto(90L)));

        verify(csConversationRepo, never()).markMemberRead(anyLong(), anyLong());
        verify(csConversationRepo, never()).markMchRead(anyLong(), anyLong());
    }

    @Test
    void clientMessageIdLookupIncludesSenderDirectionAndConversation() {
        CsMessageEntity existing = new CsMessageEntity();
        existing.setId(556L);
        when(csMessageRepo.findOneByClientMsgId(100L, CsMsgDirectionEnum.MCH2MEM.getIntValue(), "merchant-same-id"))
                .thenReturn(existing);

        service.handleMsgMch2Mem(command("merchant-same-id"), "200");

        verify(csMessageRepo).findOneByClientMsgId(100L, CsMsgDirectionEnum.MCH2MEM.getIntValue(), "merchant-same-id");
        verify(csMessageRepo, times(0)).findOneByClientMsgId(
                100L, CsMsgDirectionEnum.MEM2MCH.getIntValue(), "merchant-same-id");
    }

    private MsgCommand command(String clientMsgId) {
        MsgCommand command = new MsgCommand();
        MsgCommand.Payload payload = new MsgCommand.Payload();
        payload.setConversationId(100L);
        payload.setContent("hello");
        payload.setType(CsMsgTypeEnum.TEXT.getIntValue());
        payload.setClientMsgId(clientMsgId);
        command.setPayload(payload);
        return command;
    }

    private CsConversationReadDto readDto(long messageId) {
        CsConversationReadDto dto = new CsConversationReadDto();
        dto.setConversationId(100L);
        dto.setLastReadMessageId(messageId);
        return dto;
    }
}
