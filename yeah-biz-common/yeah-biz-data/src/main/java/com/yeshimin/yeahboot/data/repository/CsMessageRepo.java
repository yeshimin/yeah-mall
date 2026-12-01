package com.yeshimin.yeahboot.data.repository;

import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.domain.entity.CsConversationEntity;
import com.yeshimin.yeahboot.data.domain.entity.CsMessageEntity;
import com.yeshimin.yeahboot.data.mapper.CsMessageMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

@Slf4j
@Repository
public class CsMessageRepo extends BaseRepo<CsMessageMapper, CsMessageEntity> {

    /**
     * createOne
     */
    public CsMessageEntity createOne(CsConversationEntity conversation, Integer msgDirection,
                                     Long msgFrom, Long msgTo, String msgContent, Integer msgType,
                                     String clientMsgId) {
        CsMessageEntity entity = new CsMessageEntity();
        entity.setMchId(conversation.getMchId());
        entity.setShopId(conversation.getShopId());
        entity.setMemberId(conversation.getMemberId());
        entity.setConversationId(conversation.getId());
        entity.setMsgDirection(msgDirection);
        entity.setMsgFrom(msgFrom);
        entity.setMsgTo(msgTo);
        entity.setMsgContent(msgContent);
        entity.setMsgType(msgType);
        entity.setClientMsgId(clientMsgId == null || clientMsgId.trim().isEmpty() ? null : clientMsgId);
        this.save(entity);
        return entity;
    }

    /**
     * 查询同一会话、同一发送方的客户端消息，用于幂等重放。
     */
    public CsMessageEntity findOneByClientMsgId(Long conversationId, Integer msgDirection, String clientMsgId) {
        if (clientMsgId == null || clientMsgId.trim().isEmpty()) {
            return null;
        }
        return lambdaQuery()
                .eq(CsMessageEntity::getConversationId, conversationId)
                .eq(CsMessageEntity::getMsgDirection, msgDirection)
                .eq(CsMessageEntity::getClientMsgId, clientMsgId)
                .one();
    }
}
