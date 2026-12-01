package com.yeshimin.yeahboot.merchant.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.common.domain.base.IdDto;
import com.yeshimin.yeahboot.common.domain.base.R;
import com.yeshimin.yeahboot.data.domain.dto.CsConversationQueryDto;
import com.yeshimin.yeahboot.data.domain.dto.CsConversationReadDto;
import com.yeshimin.yeahboot.data.domain.entity.CsConversationEntity;
import com.yeshimin.yeahboot.data.domain.entity.CsMessageEntity;
import com.yeshimin.yeahboot.data.domain.vo.CsConversationInfoVo;
import com.yeshimin.yeahboot.data.domain.vo.CsConversationPresenceVo;
import com.yeshimin.yeahboot.data.domain.vo.CsConversationVo;
import com.yeshimin.yeahboot.data.mapper.CsConversationMapper;
import com.yeshimin.yeahboot.data.repository.CsConversationRepo;
import com.yeshimin.yeahboot.merchant.controller.base.ShopCrudController;
import com.yeshimin.yeahboot.merchant.service.MchCsConversationService;
import com.yeshimin.yeahboot.service.CsChatService;
import com.yeshimin.yeahboot.ws.mq.command.BaseCommand;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/mch/csConversation")
public class MchCsConversationController
        extends ShopCrudController<CsConversationMapper, CsConversationEntity, CsConversationRepo> {

    private final MchCsConversationService service;
    private final CsChatService csChatService;

    public MchCsConversationController(CsConversationRepo repo, MchCsConversationService service,
                                       CsChatService csChatService) {
        // 由于lombok方案无法实现构造方法中调用super，只能显式调用
        super(repo);
        this.service = service;
        this.csChatService = csChatService;
        super.setModule("mch:csConversation").disableCreate().disableUpdate().disableDelete();
    }

    // ================================================================================

    /**
     * 查询会话列表
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/query")
    public R<Page<CsConversationVo>> query(Page<CsConversationVo> page, CsConversationQueryDto query) {
        Long userId = super.getUserId();
        return R.ok(service.query(userId, page, query));
    }

    /**
     * 查询会话消息
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/messages")
    public R<Page<CsMessageEntity>> queryMessages(Page<CsMessageEntity> page, @RequestParam Long conversationId) {
        Long userId = super.getUserId();
        return R.ok(service.queryMessages(userId, page, conversationId));
    }

    /**
     * 初始化会话
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/init")
    public R<CsConversationInfoVo> initConversation(@Validated @RequestBody IdDto dto) {
        Long userId = super.getUserId();
        return R.ok(service.initConversation(userId, dto.getId()));
    }

    /**
     * 标记商家已读
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/read")
    public R<Void> read(@Validated @RequestBody CsConversationReadDto dto) {
        service.markRead(super.getUserId(), dto);
        return R.ok();
    }

    /**
     * 商家未读汇总
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/unreadCount")
    public R<Long> unreadCount() {
        return R.ok(service.unreadCount(super.getUserId()));
    }

    /**
     * 会话双方在线状态
     */
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/presence")
    public R<CsConversationPresenceVo> presence(@RequestParam Long conversationId) {
        return R.ok(service.presence(super.getUserId(), conversationId));
    }

    /**
     * 发送商家客服消息
     */
    @PreAuthorize("isAuthenticated()")
    @PostMapping("/sendMessage")
    public R<Void> sendMessage(@RequestBody BaseCommand command) {
        // HTTP写入复用现有WebSocket业务处理，保证鉴权、落库和推送行为一致。
        csChatService.handleMsgMch2Mem(command, String.valueOf(super.getUserId()));
        return R.ok();
    }
}
