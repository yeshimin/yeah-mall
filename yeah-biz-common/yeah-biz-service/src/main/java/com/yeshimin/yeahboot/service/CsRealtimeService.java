package com.yeshimin.yeahboot.service;

import com.alibaba.fastjson2.JSON;
import com.yeshimin.yeahboot.data.domain.vo.CsConversationPresenceVo;
import com.yeshimin.yeahboot.ws.websocket.config.WebSocketProperties;
import com.yeshimin.yeahboot.ws.websocket.service.WebSocketService;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;

/**
 * 客服跨实例实时消息服务
 */
@Slf4j
@Service
public class CsRealtimeService implements MessageListener {

    public static final String CHANNEL = "yeah-mall:cs:realtime";
    public static final String ONLINE_KEY_PREFIX = "cs:online:";
    private static final int DEFAULT_HEARTBEAT_INTERVAL_SECONDS = 30;

    private final StringRedisTemplate redisTemplate;
    private final WebSocketService webSocketService;
    private final Duration onlineTtl;
    private final String instanceId = UUID.randomUUID().toString();

    public CsRealtimeService(StringRedisTemplate redisTemplate, WebSocketService webSocketService,
                             WebSocketProperties webSocketProperties) {
        this.redisTemplate = redisTemplate;
        this.webSocketService = webSocketService;
        Integer interval = webSocketProperties.getHeartbeat() == null
                ? null : webSocketProperties.getHeartbeat().getInterval();
        long heartbeatSeconds = interval == null || interval <= 0
                ? DEFAULT_HEARTBEAT_INTERVAL_SECONDS : interval.longValue();
        // 在线状态保留3个心跳周期，容忍偶发心跳抖动且不会长期滞留。
        this.onlineTtl = Duration.ofSeconds(heartbeatSeconds * 3);
    }

    /**
     * 刷新用户在线状态，商家主体ID即mchId，不使用客服员工ID。
     */
    public void markOnline(String subject, String userId) {
        if (subject == null || userId == null) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(ONLINE_KEY_PREFIX + subject + ":" + userId, "1", onlineTtl);
        } catch (Exception exception) {
            log.warn("刷新客服在线状态失败: {}:{}", subject, userId);
        }
    }

    public boolean isOnline(String subject, String userId) {
        if (subject == null || userId == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(ONLINE_KEY_PREFIX + subject + ":" + userId));
        } catch (Exception exception) {
            log.warn("查询客服在线状态失败: {}:{}", subject, userId);
            return false;
        }
    }

    public CsConversationPresenceVo getPresence(Long memberId, Long mchId) {
        CsConversationPresenceVo vo = new CsConversationPresenceVo();
        vo.setMemberOnline(this.isOnline("app", String.valueOf(memberId)));
        vo.setMchOnline(this.isOnline("mch", String.valueOf(mchId)));
        return vo;
    }

    /**
     * 在业务事务提交后发布实时消息
     */
    public void publishAfterCommit(String message, String subject, String userId) {
        RealtimeMessage realtimeMessage = new RealtimeMessage();
        realtimeMessage.setMessage(message);
        realtimeMessage.setSubject(subject);
        realtimeMessage.setUserId(userId);

        Runnable publishTask = () -> this.publish(realtimeMessage);
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            // 消息落库成功后再通知接收端，避免客户端看到最终回滚的数据。
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    publishTask.run();
                }
            });
            return;
        }
        publishTask.run();
    }

    /**
     * 接收跨实例广播并推送到当前实例持有的WebSocket会话
     */
    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            String body = new String(message.getBody(), StandardCharsets.UTF_8);
            RealtimeMessage realtimeMessage = JSON.parseObject(body, RealtimeMessage.class);
            if (Objects.equals(instanceId, realtimeMessage.getSourceInstanceId())) {
                return;
            }
            webSocketService.sendMessageToUser(
                    realtimeMessage.getMessage(), realtimeMessage.getSubject(), realtimeMessage.getUserId());
        } catch (Exception exception) {
            log.error("处理客服实时消息失败", exception);
        }
    }

    private void publish(RealtimeMessage realtimeMessage) {
        // 先覆盖目标连接恰好位于当前进程的场景。
        try {
            webSocketService.sendMessageToUser(
                    realtimeMessage.getMessage(), realtimeMessage.getSubject(), realtimeMessage.getUserId());
        } catch (Exception exception) {
            // 本机推送失败不能影响已经提交的聊天消息，也不能阻断其他实例接收广播。
            log.error("推送客服本机实时消息失败", exception);
        }
        realtimeMessage.setSourceInstanceId(instanceId);
        try {
            // 其他运行实例收到广播后，只向各自持有的目标会话推送。
            redisTemplate.convertAndSend(CHANNEL, JSON.toJSONString(realtimeMessage));
        } catch (Exception exception) {
            // 实时通道异常不能影响已经成功提交的聊天消息，本机推送已在广播前执行。
            log.error("发布客服跨实例实时消息失败", exception);
        }
    }

    @Data
    public static class RealtimeMessage {
        private String message;
        private String subject;
        private String userId;
        private String sourceInstanceId;
    }
}
