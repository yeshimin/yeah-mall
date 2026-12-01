package com.yeshimin.yeahboot.data.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.data.domain.dto.CsConversationQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.CsConversationEntity;
import com.yeshimin.yeahboot.data.domain.vo.CsConversationVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface CsConversationMapper extends BaseMapper<CsConversationEntity> {

    /**
     * 查询会话列表
     */
    Page<CsConversationVo> query(Page<CsConversationVo> page,
                                 @Param("mchId") Long mchId,
                                 @Param("query") CsConversationQueryDto query);

    /**
     * 发送、已读操作串行化，保证同一会话的游标与未读数一致。
     */
    @Select("SELECT * FROM s_cs_conversation WHERE id = #{id} AND deleted = 0 FOR UPDATE")
    CsConversationEntity selectByIdForUpdate(@Param("id") Long id);

    /**
     * GREATEST保证已读游标不回退，并按生效游标重算会员未读数。
     */
    @Update("UPDATE s_cs_conversation SET "
            + "member_last_read_message_id = GREATEST(COALESCE(member_last_read_message_id, 0), #{lastReadMessageId}), "
            + "member_unread_count = (SELECT COUNT(*) FROM s_cs_message m "
            + "WHERE m.conversation_id = #{conversationId} AND m.deleted = 0 AND m.msg_direction = 2 "
            + "AND m.id > GREATEST(COALESCE(member_last_read_message_id, 0), #{lastReadMessageId})) "
            + "WHERE id = #{conversationId} AND deleted = 0")
    int markMemberRead(@Param("conversationId") Long conversationId,
                       @Param("lastReadMessageId") Long lastReadMessageId);

    /**
     * GREATEST保证已读游标不回退，并按生效游标重算商家未读数。
     */
    @Update("UPDATE s_cs_conversation SET "
            + "mch_last_read_message_id = GREATEST(COALESCE(mch_last_read_message_id, 0), #{lastReadMessageId}), "
            + "mch_unread_count = (SELECT COUNT(*) FROM s_cs_message m "
            + "WHERE m.conversation_id = #{conversationId} AND m.deleted = 0 AND m.msg_direction = 1 "
            + "AND m.id > GREATEST(COALESCE(mch_last_read_message_id, 0), #{lastReadMessageId})) "
            + "WHERE id = #{conversationId} AND deleted = 0")
    int markMchRead(@Param("conversationId") Long conversationId,
                    @Param("lastReadMessageId") Long lastReadMessageId);
}
