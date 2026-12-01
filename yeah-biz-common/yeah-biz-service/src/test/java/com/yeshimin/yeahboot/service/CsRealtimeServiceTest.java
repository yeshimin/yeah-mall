package com.yeshimin.yeahboot.service;

import com.yeshimin.yeahboot.ws.websocket.config.WebSocketProperties;
import com.yeshimin.yeahboot.ws.websocket.service.WebSocketService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CsRealtimeServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private WebSocketService webSocketService;
    @Mock
    private ValueOperations<String, String> valueOperations;
    @Mock
    private WebSocketProperties webSocketProperties;

    private CsRealtimeService service;

    @BeforeEach
    void setUp() {
        WebSocketProperties.Heartbeat heartbeat = new WebSocketProperties.Heartbeat();
        heartbeat.setInterval(20);
        when(webSocketProperties.getHeartbeat()).thenReturn(heartbeat);
        service = new CsRealtimeService(redisTemplate, webSocketService, webSocketProperties);
    }

    @Test
    void merchantPresenceUsesMerchantIdAndThreeHeartbeatTtl() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        service.markOnline("mch", "200");

        verify(valueOperations).set("cs:online:mch:200", "1", Duration.ofSeconds(60));
    }

    @Test
    void presenceChecksMemberAndMerchantKeys() {
        when(redisTemplate.hasKey("cs:online:app:300")).thenReturn(true);
        when(redisTemplate.hasKey("cs:online:mch:200")).thenReturn(false);

        assertEquals(Boolean.TRUE, service.getPresence(300L, 200L).getMemberOnline());
        assertEquals(Boolean.FALSE, service.getPresence(300L, 200L).getMchOnline());
    }

    @Test
    void redisFailureDoesNotBreakPresenceOrMessageActivity() {
        when(redisTemplate.opsForValue()).thenThrow(new RuntimeException("redis unavailable"));
        when(redisTemplate.hasKey("cs:online:app:300"))
                .thenThrow(new RuntimeException("redis unavailable"));

        service.markOnline("app", "300");

        assertFalse(service.isOnline("app", "300"));
        assertFalse(service.getPresence(300L, 200L).getMemberOnline());
    }
}
