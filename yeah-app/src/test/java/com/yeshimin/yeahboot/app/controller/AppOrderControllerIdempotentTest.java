package com.yeshimin.yeahboot.app.controller;

import com.yeshimin.yeahboot.app.domain.dto.GroupBuyOrderSubmitDto;
import com.yeshimin.yeahboot.app.domain.dto.OrderSubmitDto;
import com.yeshimin.yeahboot.flowcontrol.idempotent.Idempotent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

class AppOrderControllerIdempotentTest {

    @Test
    void submitEndpointsDeclareIdempotent() throws NoSuchMethodException {
        assertNotNull(AppOrderController.class.getMethod("submit", OrderSubmitDto.class, String.class)
                .getAnnotation(Idempotent.class));
        assertNotNull(AppOrderController.class.getMethod("submitForGroupBuy", GroupBuyOrderSubmitDto.class, String.class)
                .getAnnotation(Idempotent.class));
        assertNotNull(AppOrderController.class.getMethod("submitForSeckill", OrderSubmitDto.class, String.class)
                .getAnnotation(Idempotent.class));
    }
}
