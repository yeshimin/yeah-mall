package com.yeshimin.yeahboot.data.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.yeshimin.yeahboot.data.domain.base.ShopConditionBaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 客服会话表
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("s_cs_conversation")
public class CsConversationEntity extends ShopConditionBaseEntity<CsConversationEntity> {

    /**
     * 会员ID
     */
    private Long memberId;

    /**
     * 最后消息内容
     */
    private String lastMessage;

    /**
     * 最后消息时间
     */
    private LocalDateTime lastMessageTime;

    /**
     * 会员未读数（商家发送给会员的消息）
     */
    private Integer memberUnreadCount;

    /**
     * 商家未读数（会员发送给商家的消息）
     */
    private Integer mchUnreadCount;

    /**
     * 会员最后已读消息ID
     */
    private Long memberLastReadMessageId;

    /**
     * 商家最后已读消息ID
     */
    private Long mchLastReadMessageId;
}
