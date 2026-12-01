package com.yeshimin.yeahboot;

import com.aliyun.dysmsapi20170525.Client;
import com.aliyun.dysmsapi20170525.models.QuerySendDetailsRequest;
import com.aliyun.dysmsapi20170525.models.QuerySendDetailsResponse;
import com.aliyun.dysmsapi20170525.models.SendSmsRequest;
import com.aliyun.dysmsapi20170525.models.SendSmsResponse;
import com.yeshimin.yeahboot.common.common.enums.SysConfigEnum;
import com.yeshimin.yeahboot.common.common.properties.NotificationAliyunSmsProperties;
import com.yeshimin.yeahboot.data.service.DynamicConfigService;
import com.yeshimin.yeahboot.notification.repository.NotifSmsApiLogRepo;
import com.yeshimin.yeahboot.notification.service.SmsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SmsServiceTests {

    @Mock
    private Client client;
    @Mock
    private NotificationAliyunSmsProperties properties;
    @Mock
    private DynamicConfigService dynamicConfigService;
    @Mock
    private NotifSmsApiLogRepo notifSmsApiLogRepo;

    private SmsService smsService;

    @BeforeEach
    void setUp() {
        smsService = new SmsService(properties, dynamicConfigService, notifSmsApiLogRepo);
        ReflectionTestUtils.setField(smsService, "client", client);
    }

    @Test
    void sendsConfiguredTemplateAndRecordsResponse() throws Exception {
        SendSmsResponse response = new SendSmsResponse();
        when(dynamicConfigService.getString(SysConfigEnum.GLOBAL_SMS_ALIYUN_TEMPLATE_CODE)).thenReturn("template-code");
        when(dynamicConfigService.getString(SysConfigEnum.GLOBAL_SMS_ALIYUN_SIGN_NAME)).thenReturn("test-sign");
        when(client.sendSms(any(SendSmsRequest.class))).thenReturn(response);

        SendSmsResponse result = smsService.sendSms("123456", "13800000000");

        assertSame(response, result);
        ArgumentCaptor<SendSmsRequest> requestCaptor = ArgumentCaptor.forClass(SendSmsRequest.class);
        verify(client).sendSms(requestCaptor.capture());
        SendSmsRequest request = requestCaptor.getValue();
        assertEquals("13800000000", request.getPhoneNumbers());
        assertEquals("test-sign", request.getSignName());
        assertEquals("template-code", request.getTemplateCode());
        verify(notifSmsApiLogRepo).createOne(anyString(), anyString());
    }

    @Test
    void queriesSendDetailsAndRecordsResponse() throws Exception {
        QuerySendDetailsResponse response = new QuerySendDetailsResponse();
        when(client.querySendDetails(any(QuerySendDetailsRequest.class))).thenReturn(response);

        QuerySendDetailsResponse result = smsService.querySendDetails("biz-id", "13800000000", "2026-11-28", 1L, 10L);

        assertSame(response, result);
        ArgumentCaptor<QuerySendDetailsRequest> requestCaptor = ArgumentCaptor.forClass(QuerySendDetailsRequest.class);
        verify(client).querySendDetails(requestCaptor.capture());
        QuerySendDetailsRequest request = requestCaptor.getValue();
        assertEquals("biz-id", request.getBizId());
        assertEquals("13800000000", request.getPhoneNumber());
        assertEquals("2026-11-28", request.getSendDate());
        assertEquals(1L, request.getCurrentPage().longValue());
        assertEquals(10L, request.getPageSize().longValue());
        verify(notifSmsApiLogRepo).createOne(anyString(), anyString());
    }
}
