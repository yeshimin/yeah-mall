package com.yeshimin.yeahboot.app.domain.vo;

import com.yeshimin.yeahboot.common.domain.base.BaseDomain;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * App客服会话列表项
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AppCsConversationVo extends BaseDomain {

    /**
     * 会话ID
     */
    private Long id;

    /**
     * 商家ID
     */
    private Long mchId;

    /**
     * 店铺ID
     */
    private Long shopId;

    /**
     * 店铺名称
     */
    private String shopName;

    /**
     * 店铺Logo
     */
    private String shopLogo;

    /**
     * 最后一条消息摘要
     */
    private String lastMessage;

    /**
     * 最后一条消息时间
     */
    private LocalDateTime lastMessageTime;

    /**
     * 会员未读数
     */
    private Integer memberUnreadCount;

    /**
     * 商家未读数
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
