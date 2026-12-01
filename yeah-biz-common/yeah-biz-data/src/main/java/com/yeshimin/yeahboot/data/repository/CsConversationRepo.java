package com.yeshimin.yeahboot.data.repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.common.repository.base.BaseRepo;
import com.yeshimin.yeahboot.data.domain.dto.CsConversationQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.CsConversationEntity;
import com.yeshimin.yeahboot.data.domain.vo.CsConversationVo;
import com.yeshimin.yeahboot.data.mapper.CsConversationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Objects;

@Repository
@RequiredArgsConstructor
public class CsConversationRepo extends BaseRepo<CsConversationMapper, CsConversationEntity> {

    private final CsConversationMapper csConversationMapper;

    /**
     * 查询或创建买家与店铺之间的唯一客服会话
     */
    public CsConversationEntity getOrCreateOne(Long mchId, Long shopId, Long memberId) {
        CsConversationEntity entity = this.findOneForUnique(mchId, shopId, memberId);
        if (entity == null) {
            entity = new CsConversationEntity();
            entity.setMchId(mchId);
            entity.setShopId(shopId);
            entity.setMemberId(memberId);
            try {
                this.save(entity);
                return entity;
            } catch (DuplicateKeyException exception) {
                // 并发首次咨询时由唯一索引保留一个会话，失败请求复用已创建记录。
                return this.findOneForUnique(mchId, shopId, memberId);
            }
        }
        return entity;
    }

    /**
     * 按商家、店铺和买家查询有效会话
     */
    public CsConversationEntity findOneForUnique(Long mchId, Long shopId, Long memberId) {
        return lambdaQuery()
                .eq(CsConversationEntity::getMchId, mchId)
                .eq(CsConversationEntity::getShopId, shopId)
                .eq(CsConversationEntity::getMemberId, memberId)
                .one();
    }

    /**
     * 查询会话列表
     */
    public Page<CsConversationVo> query(Page<CsConversationVo> page, Long mchId, CsConversationQueryDto query) {
        return csConversationMapper.query(page, mchId, query);
    }

    /**
     * 更新会话最后一条消息摘要
     */
    public CsConversationEntity updateLastMessage(CsConversationEntity entity,
                                                  String lastMessage, LocalDateTime lastMessageTime) {
        entity.setLastMessage(lastMessage);
        entity.setLastMessageTime(lastMessageTime);
        // 只更新摘要字段，避免实体中的旧未读数覆盖并发原子增量。
        this.lambdaUpdate()
                .eq(CsConversationEntity::getId, entity.getId())
                .set(CsConversationEntity::getLastMessage, lastMessage)
                .set(CsConversationEntity::getLastMessageTime, lastMessageTime)
                .update();
        return entity;
    }

    /**
     * 锁定会话，串行化同一会话的发送和已读更新。
     */
    public CsConversationEntity getOneByIdForUpdate(Long id) {
        CsConversationEntity entity = csConversationMapper.selectByIdForUpdate(id);
        if (entity == null) {
            throw new BaseException("会话不存在");
        }
        return entity;
    }

    /**
     * 原子增加会员未读数。
     */
    public void incrementMemberUnread(Long conversationId) {
        this.lambdaUpdate()
                .setSql("member_unread_count = COALESCE(member_unread_count, 0) + 1")
                .eq(CsConversationEntity::getId, conversationId)
                .update();
    }

    /**
     * 原子增加商家未读数。
     */
    public void incrementMchUnread(Long conversationId) {
        this.lambdaUpdate()
                .setSql("mch_unread_count = COALESCE(mch_unread_count, 0) + 1")
                .eq(CsConversationEntity::getId, conversationId)
                .update();
    }

    public int markMemberRead(Long conversationId, Long lastReadMessageId) {
        return csConversationMapper.markMemberRead(conversationId, lastReadMessageId);
    }

    public int markMchRead(Long conversationId, Long lastReadMessageId) {
        return csConversationMapper.markMchRead(conversationId, lastReadMessageId);
    }

    /**
     * 汇总当前身份在数据范围内的未读数。
     */
    public Long sumUnreadCount(boolean member, Long userId, Long shopId) {
        QueryWrapper<CsConversationEntity> wrapper = new QueryWrapper<>();
        wrapper.select(member ? "COALESCE(SUM(member_unread_count), 0)" : "COALESCE(SUM(mch_unread_count), 0)");
        wrapper.eq(member ? "member_id" : "mch_id", userId);
        wrapper.eq("deleted", 0);
        if (shopId != null) {
            wrapper.eq("shop_id", shopId);
        }
        return csConversationMapper.selectObjs(wrapper).stream()
                .filter(Objects::nonNull)
                .map(value -> ((Number) value).longValue())
                .findFirst()
                .orElse(0L);
    }
}
