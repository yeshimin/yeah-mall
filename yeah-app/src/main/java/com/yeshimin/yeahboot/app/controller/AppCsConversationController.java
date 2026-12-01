package com.yeshimin.yeahboot.app.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.app.domain.dto.ConversationInitDto;
import com.yeshimin.yeahboot.app.domain.vo.AppCsConversationVo;
import com.yeshimin.yeahboot.app.service.AppCsConversationService;
import com.yeshimin.yeahboot.common.controller.base.BaseController;
import com.yeshimin.yeahboot.common.domain.base.R;
import com.yeshimin.yeahboot.data.domain.dto.CsConversationReadDto;
import com.yeshimin.yeahboot.data.domain.entity.CsConversationEntity;
import com.yeshimin.yeahboot.data.domain.entity.CsMessageEntity;
import com.yeshimin.yeahboot.data.domain.vo.CsConversationInfoVo;
import com.yeshimin.yeahboot.data.domain.vo.CsConversationPresenceVo;
import com.yeshimin.yeahboot.ws.mq.command.BaseCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/app/csConversation")
@RequiredArgsConstructor
public class AppCsConversationController extends BaseController {

    private final AppCsConversationService service;

    // ================================================================================

    /**
     * 初始化会话
     * 如果已存在则返回已存在的会话
     */
    @PostMapping("/init")
    public R<CsConversationInfoVo> initConversation(@Validated @RequestBody ConversationInitDto dto) {
        Long userId = super.getUserId();
        return R.ok(service.initConversation(userId, dto.getConversationId(), dto.getShopId()));
    }

    /**
     * 查询会话列表
     */
    @GetMapping("/query")
    public R<Page<AppCsConversationVo>> query(Page<CsConversationEntity> page) {
        Long userId = super.getUserId();
        return R.ok(service.query(userId, page));
    }

    /**
     * 查询会话消息
     */
    @GetMapping("/messages")
    public R<Page<CsMessageEntity>> queryMessages(Page<CsMessageEntity> page, @RequestParam Long conversationId) {
        Long userId = super.getUserId();
        return R.ok(service.queryMessages(userId, page, conversationId));
    }

    /**
     * 标记买家已读
     */
    @PostMapping("/read")
    public R<Void> read(@Validated @RequestBody CsConversationReadDto dto) {
        service.markRead(super.getUserId(), dto);
        return R.ok();
    }

    /**
     * 买家未读汇总
     */
    @GetMapping("/unreadCount")
    public R<Long> unreadCount() {
        return R.ok(service.unreadCount(super.getUserId()));
    }

    /**
     * 会话双方在线状态
     */
    @GetMapping("/presence")
    public R<CsConversationPresenceVo> presence(@RequestParam Long conversationId) {
        return R.ok(service.presence(super.getUserId(), conversationId));
    }

    /**
     * 发送买家客服消息
     */
    @PostMapping("/sendMessage")
    public R<Void> sendMessage(@RequestBody BaseCommand command) {
        service.sendMessage(super.getUserId(), command);
        return R.ok();
    }
}
