package com.yeshimin.yeahboot.app.service;

import com.yeshimin.yeahboot.data.repository.ShopRepo;
import com.yeshimin.yeahboot.service.ShopDistributionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppDistributionServiceTest {

    @Mock
    private MallAppContextService mallAppContextService;
    @Mock
    private ShopRepo shopRepo;
    @Mock
    private ShopDistributionService shopDistributionService;
    @InjectMocks
    private AppDistributionService service;

    @Test
    void platformBindLeavesShopScopeToInviteCode() {
        when(mallAppContextService.isShopMode()).thenReturn(false);

        service.bind(7L, "INVITE");

        verify(shopDistributionService).bindRelation("INVITE", 7L, "login", null);
    }

    @Test
    void shopBindPassesCurrentShopScope() {
        when(mallAppContextService.isShopMode()).thenReturn(true);
        when(mallAppContextService.getShopId()).thenReturn(3L);

        service.bind(7L, "INVITE");

        verify(shopDistributionService).bindRelation("INVITE", 7L, "login", 3L);
    }

    @Test
    void shopVisitRejectsOtherShopScopeDownstream() {
        when(mallAppContextService.isShopMode()).thenReturn(true);
        when(mallAppContextService.getShopId()).thenReturn(3L);

        service.visit("INVITE", 7L);

        verify(shopDistributionService).recordVisitEvent("INVITE", 7L, 3L);
    }
}
