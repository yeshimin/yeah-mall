package com.yeshimin.yeahboot.data.domain.vo;

import lombok.Data;

/**
 * 客服会话双方在线状态
 */
@Data
public class CsConversationPresenceVo {

    private Boolean memberOnline;

    private Boolean mchOnline;
}
