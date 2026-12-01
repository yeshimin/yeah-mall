package com.yeshimin.yeahboot.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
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
import com.yeshimin.yeahboot.ws.mq.command.BaseCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/**
 * 客服聊天服务，多端共用
 */
@Service
@RequiredArgsConstructor
public class CsChatService {

    private final CsConversationRepo csConversationRepo;
    private final CsMessageRepo csMessageRepo;
    private final CsRealtimeService realtimeService;
    private final ValidateService validateService;
    private final StorageManager storageManager;

    /**
     * 处理买家发送给商家的消息
     */
    @Transactional(rollbackFor = Exception.class)
    public void handleMsgMem2Mch(BaseCommand baseCommand, String userId) {
        MsgCommand command = MsgCommand.parse(baseCommand);
        MsgCommand.Payload payload = command.getPayload();
        if (payload == null) {
            throw new BaseException("参数错误");
        }
        // 参数和消息类型必须在持久化之前完成校验。
        if (validateService.hasError(payload)) {
            throw new BaseException("参数错误");
        }
        CsMsgTypeEnum msgType = CsMsgTypeEnum.of(String.valueOf(payload.getType()));
        if (msgType == null) {
            throw new BaseException("type参数错误");
        }

        // 登录买家只能向自己的会话发送消息；行锁保证clientMsgId并发重放只落库一次。
        CsConversationEntity conversation = csConversationRepo.getOneByIdForUpdate(payload.getConversationId());
        if (!Objects.equals(userId, String.valueOf(conversation.getMemberId()))) {
            throw new BaseException("会话权限错误");
        }
        realtimeService.markOnline("app", userId);
        CsMessageEntity duplicate = csMessageRepo.findOneByClientMsgId(
                conversation.getId(), CsMsgDirectionEnum.MEM2MCH.getIntValue(), payload.getClientMsgId());
        if (duplicate != null) {
            this.fillMessagePayload(payload, duplicate);
            return;
        }

        this.markMessageFileUsed(payload.getContent(), msgType);
        CsMessageEntity message = csMessageRepo.createOne(
                conversation,
                CsMsgDirectionEnum.MEM2MCH.getIntValue(),
                conversation.getMemberId(),
                conversation.getMchId(),
                payload.getContent(),
                payload.getType(),
                payload.getClientMsgId());
        csConversationRepo.incrementMchUnread(conversation.getId());
        csConversationRepo.updateLastMessage(
                conversation, this.getLastMessage(payload.getContent(), msgType), message.getCreateTime());
        this.fillMessagePayload(payload, message);

        // 事件路由由服务端固定，避免客户端构造无法识别或错误方向的推送命令。
        this.normalizeCommand(command, "cs-chat.mem", "msg.mem2mch");
        realtimeService.publishAfterCommit(
                JSON.toJSONString(command),
                AuthSubjectEnum.MERCHANT.getValue(),
                String.valueOf(conversation.getMchId()));
    }

    /**
     * 处理商家发送给买家的消息
     */
    @Transactional(rollbackFor = Exception.class)
    public void handleMsgMch2Mem(BaseCommand baseCommand, String userId) {
        MsgCommand command = MsgCommand.parse(baseCommand);
        MsgCommand.Payload payload = command.getPayload();
        if (payload == null) {
            throw new BaseException("参数错误");
        }
        // 参数和消息类型必须在持久化之前完成校验。
        if (validateService.hasError(payload)) {
            throw new BaseException("参数错误");
        }
        CsMsgTypeEnum msgType = CsMsgTypeEnum.of(String.valueOf(payload.getType()));
        if (msgType == null) {
            throw new BaseException("type参数错误");
        }

        // 登录商家只能向本商家的会话发送消息。
        CsConversationEntity conversation = csConversationRepo.getOneByIdForUpdate(payload.getConversationId());
        if (!Objects.equals(userId, String.valueOf(conversation.getMchId()))) {
            throw new BaseException("会话权限错误");
        }
        realtimeService.markOnline("mch", userId);
        CsMessageEntity duplicate = csMessageRepo.findOneByClientMsgId(
                conversation.getId(), CsMsgDirectionEnum.MCH2MEM.getIntValue(), payload.getClientMsgId());
        if (duplicate != null) {
            this.fillMessagePayload(payload, duplicate);
            return;
        }

        this.markMessageFileUsed(payload.getContent(), msgType);
        CsMessageEntity message = csMessageRepo.createOne(
                conversation,
                CsMsgDirectionEnum.MCH2MEM.getIntValue(),
                conversation.getMchId(),
                conversation.getMemberId(),
                payload.getContent(),
                payload.getType(),
                payload.getClientMsgId());
        csConversationRepo.incrementMemberUnread(conversation.getId());
        csConversationRepo.updateLastMessage(
                conversation, this.getLastMessage(payload.getContent(), msgType), message.getCreateTime());
        this.fillMessagePayload(payload, message);

        // 事件路由由服务端固定，避免客户端构造无法识别或错误方向的推送命令。
        this.normalizeCommand(command, "cs-chat.mch", "msg.mch2mem");
        realtimeService.publishAfterCommit(
                JSON.toJSONString(command),
                AuthSubjectEnum.APP.getValue(),
                String.valueOf(conversation.getMemberId()));
    }

    /**
     * 会员标记已读，只允许读取自己的会话。
     */
    @Transactional(rollbackFor = Exception.class)
    public void markMemberRead(Long userId, CsConversationReadDto dto) {
        if (userId == null || dto == null || dto.getConversationId() == null || dto.getLastReadMessageId() == null) {
            throw new BaseException("参数错误");
        }
        CsConversationEntity conversation = csConversationRepo.getOneByIdForUpdate(dto.getConversationId());
        if (!Objects.equals(userId, conversation.getMemberId())) {
            throw new BaseException("会话权限错误");
        }
        this.validateReadMessage(conversation.getId(), dto.getLastReadMessageId());
        realtimeService.markOnline("app", String.valueOf(userId));
        long currentCursor = conversation.getMemberLastReadMessageId() == null
                ? 0L : conversation.getMemberLastReadMessageId();
        csConversationRepo.markMemberRead(conversation.getId(),
                Math.max(currentCursor, dto.getLastReadMessageId()));
    }

    /**
     * 商家标记已读，只允许读取本商家的会话。
     */
    @Transactional(rollbackFor = Exception.class)
    public void markMchRead(Long mchId, CsConversationReadDto dto) {
        if (mchId == null || dto == null || dto.getConversationId() == null || dto.getLastReadMessageId() == null) {
            throw new BaseException("参数错误");
        }
        CsConversationEntity conversation = csConversationRepo.getOneByIdForUpdate(dto.getConversationId());
        if (!Objects.equals(mchId, conversation.getMchId())) {
            throw new BaseException("会话权限错误");
        }
        this.validateReadMessage(conversation.getId(), dto.getLastReadMessageId());
        realtimeService.markOnline("mch", String.valueOf(mchId));
        long currentCursor = conversation.getMchLastReadMessageId() == null
                ? 0L : conversation.getMchLastReadMessageId();
        csConversationRepo.markMchRead(conversation.getId(),
                Math.max(currentCursor, dto.getLastReadMessageId()));
    }

    private void validateReadMessage(Long conversationId, Long lastReadMessageId) {
        CsMessageEntity message = csMessageRepo.getOneById(lastReadMessageId, "消息不存在");
        if (!Objects.equals(conversationId, message.getConversationId())) {
            throw new BaseException("消息不属于当前会话");
        }
    }

    private void fillMessagePayload(MsgCommand.Payload payload, CsMessageEntity message) {
        payload.setMessageId(message.getId());
        payload.setCreateTime(message.getCreateTime());
    }

    private void normalizeCommand(MsgCommand command, String commandName, String subCommand) {
        command.setCategory("biz-handle");
        command.setCommand(commandName);
        command.setSubCmd(subCommand);
    }

    private String getLastMessage(String msgContent, CsMsgTypeEnum msgType) {
        if (msgType == CsMsgTypeEnum.TEXT) {
            return msgContent;
        }
        if (msgType == CsMsgTypeEnum.IMAGE) {
            return "[图片]";
        }
        if (msgType == CsMsgTypeEnum.VIDEO) {
            return "[视频]";
        }
        return "[文件]";
    }

    /**
     * 标记消息附件已被业务使用
     */
    private void markMessageFileUsed(String msgContent, CsMsgTypeEnum msgType) {
        if (msgType == CsMsgTypeEnum.TEXT) {
            return;
        }

        String fileKey = msgContent;
        if (msgType == CsMsgTypeEnum.VIDEO || msgType == CsMsgTypeEnum.FILE) {
            try {
                JSONObject metadata = JSON.parseObject(msgContent);
                fileKey = metadata == null ? null : metadata.getString("fileKey");
            } catch (RuntimeException exception) {
                throw new BaseException("附件消息格式错误");
            }
        }
        if (fileKey == null || fileKey.trim().isEmpty()) {
            throw new BaseException("附件文件不能为空");
        }
        storageManager.markUse(fileKey);
    }
}
