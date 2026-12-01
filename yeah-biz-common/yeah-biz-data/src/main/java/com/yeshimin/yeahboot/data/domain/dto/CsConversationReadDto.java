package com.yeshimin.yeahboot.data.domain.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 客服会话已读请求
 */
@Data
public class CsConversationReadDto {

    @NotNull(message = "会话ID不能为空")
    private Long conversationId;

    @NotNull(message = "最后已读消息ID不能为空")
    private Long lastReadMessageId;
}
