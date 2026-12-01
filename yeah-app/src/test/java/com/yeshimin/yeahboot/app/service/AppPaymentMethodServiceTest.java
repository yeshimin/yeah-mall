package com.yeshimin.yeahboot.app.service;

import com.yeshimin.yeahboot.app.common.properties.MockPaymentProperties;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.common.properties.WxH5PayProperties;
import com.yeshimin.yeahboot.data.common.enums.PaymentMethodEnum;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppPaymentMethodServiceTest {

    @Mock
    private MockPaymentService mockPaymentService;

    private final WxH5PayProperties h5Properties = new WxH5PayProperties();
    private AppPaymentMethodService service;

    @BeforeEach
    void enableConfiguredMethods() {
        service = new AppPaymentMethodService(mockPaymentService, h5Properties);
        h5Properties.setEnabled(true);
    }

    @Test
    void defaultsByClientAndKeepsMockDisabledByDefault() {
        assertFalse(new MockPaymentProperties().isEnabled());
        assertFalse(new WxH5PayProperties().isEnabled());
        assertEquals(PaymentMethodEnum.WX_H5, service.resolve(null, "h5"));
        assertEquals(PaymentMethodEnum.JSAPI, service.resolve(null, null));
    }

    @Test
    void mockRequiresExplicitSelectionAndAvailabilityOnEveryClient() {
        when(mockPaymentService.isAvailable()).thenReturn(true);
        assertEquals(PaymentMethodEnum.MOCK, service.resolve("mock", "H5"));
        assertEquals(PaymentMethodEnum.MOCK, service.resolve("MOCK", "mini"));
        assertEquals(PaymentMethodEnum.MOCK, service.resolve("MOCK", "android"));
        assertEquals(PaymentMethodEnum.MOCK, service.resolve("MOCK", "ios"));
        assertEquals(PaymentMethodEnum.MOCK, service.resolve("MOCK", null));

        when(mockPaymentService.isAvailable()).thenReturn(false);
        assertThrows(BaseException.class, () -> service.resolve("MOCK", "mini"));
    }

    @Test
    void h5RequiresH5ClientAndConfiguration() {
        h5Properties.setEnabled(false);
        assertThrows(BaseException.class, () -> service.resolve("WX_H5", "h5"));
        h5Properties.setEnabled(true);
        assertThrows(BaseException.class, () -> service.resolve("WX_H5", "mini"));
        assertThrows(BaseException.class, () -> service.resolve("UNKNOWN", "h5"));
    }

    @Test
    void orderCannotSwitchFixedPaymentMethod() {
        OrderEntity order = new OrderEntity();
        order.setPaymentMethod("WX_H5");
        assertEquals(PaymentMethodEnum.WX_H5, service.resolveForOrder(order, null, "h5"));
        assertThrows(BaseException.class, () -> service.resolveForOrder(order, "MOCK", "h5"));
    }

    @Test
    void mapsTradeTypes() {
        assertEquals("H5", service.tradeType(PaymentMethodEnum.WX_H5));
        assertEquals("MOCK", service.tradeType(PaymentMethodEnum.MOCK));
        assertEquals("JSAPI", service.tradeType(PaymentMethodEnum.JSAPI));
    }
}
