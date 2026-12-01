package com.yeshimin.yeahboot.service;

import com.yeshimin.yeahboot.data.common.enums.DistributionCommissionStatusEnum;
import com.yeshimin.yeahboot.data.common.enums.DistributionPromoterStatusEnum;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionCommissionEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionPromoterEntity;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionRelationEntity;
import com.yeshimin.yeahboot.data.domain.vo.DistributionCenterVo;
import com.yeshimin.yeahboot.data.repository.MchDistributionCommissionRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionConfigRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionEventRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionPayoutRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionProductRateRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionPromoterRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionRelationRepo;
import com.yeshimin.yeahboot.data.repository.MemberRepo;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import com.yeshimin.yeahboot.data.repository.ProductSpuRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockConstructionWithAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShopDistributionServiceTest {

    @Mock
    private MchDistributionConfigRepo configRepo;
    @Mock
    private MchDistributionPromoterRepo promoterRepo;
    @Mock
    private MchDistributionRelationRepo relationRepo;
    @Mock
    private MchDistributionEventRepo eventRepo;
    @Mock
    private MchDistributionProductRateRepo productRateRepo;
    @Mock
    private MchDistributionCommissionRepo commissionRepo;
    @Mock
    private MchDistributionPayoutRepo payoutRepo;
    @Mock
    private MemberRepo memberRepo;
    @Mock
    private ProductSpuRepo productSpuRepo;
    @Mock
    private OrderRepo orderRepo;
    @InjectMocks
    private ShopDistributionService service;

    @Test
    void bindRelationRejectsInviteCodeFromAnotherShop() {
        when(promoterRepo.findByInviteCode("CODE")).thenReturn(approvedPromoter(2L));

        assertFalse(service.bindRelation("CODE", 20L, "login", 1L));

        verifyNoInteractions(relationRepo, eventRepo);
    }

    @Test
    void platformBindRelationUsesInviteCodeShop() {
        when(promoterRepo.findByInviteCode("CODE")).thenReturn(approvedPromoter(2L));

        try (MockedConstruction<MchDistributionRelationEntity> relations = mockRelationConstruction()) {
            assertTrue(service.bindRelation("CODE", 20L, "login", null));

            verify(relations.constructed().get(0)).insert();
            verify(eventRepo).insertIdempotent(org.mockito.ArgumentMatchers.any());
        }
    }

    @Test
    void shopBindRelationAcceptsMatchingShop() {
        when(promoterRepo.findByInviteCode("CODE")).thenReturn(approvedPromoter(2L));

        try (MockedConstruction<MchDistributionRelationEntity> relations = mockRelationConstruction()) {
            assertTrue(service.bindRelation("CODE", 20L, "login", 2L));

            verify(relations.constructed().get(0)).insert();
            verify(eventRepo).insertIdempotent(org.mockito.ArgumentMatchers.any());
        }
    }

    @Test
    void centerSeparatesExpectedPendingAvailableAndSettledCommission() {
        when(relationRepo.listByShopIdAndPromoterMemberId(1L, 10L)).thenReturn(java.util.Collections.emptyList());
        when(relationRepo.listByShopId(1L)).thenReturn(java.util.Collections.emptyList());
        when(commissionRepo.listByPromoter(1L, 10L)).thenReturn(Arrays.asList(
                commission(DistributionCommissionStatusEnum.WAIT_ORDER.getValue(), "10.00", null),
                commission(DistributionCommissionStatusEnum.PENDING.getValue(), "20.00", LocalDateTime.now().minusDays(1)),
                commission(DistributionCommissionStatusEnum.PENDING.getValue(), "30.00", LocalDateTime.now().plusDays(1)),
                commission(DistributionCommissionStatusEnum.PAYING.getValue(), "40.00", null),
                commission(DistributionCommissionStatusEnum.SETTLED.getValue(), "50.00", null),
                commission(DistributionCommissionStatusEnum.CANCELED.getValue(), "60.00", null)));

        DistributionCenterVo result = service.center(1L, 10L);

        assertEquals(new BigDecimal("150.00"), result.getTotalCommission());
        assertEquals(new BigDecimal("10.00"), result.getExpectedCommission());
        assertEquals(new BigDecimal("70.00"), result.getPendingCommission());
        assertEquals(new BigDecimal("20.00"), result.getAvailableCommission());
        assertEquals(new BigDecimal("50.00"), result.getSettledCommission());
    }

    private MchDistributionCommissionEntity commission(String status, String amount, LocalDateTime availableTime) {
        MchDistributionCommissionEntity commission = new MchDistributionCommissionEntity();
        commission.setStatus(status);
        commission.setAmount(new BigDecimal(amount));
        commission.setAvailableTime(availableTime);
        return commission;
    }

    private MchDistributionPromoterEntity approvedPromoter(Long shopId) {
        MchDistributionPromoterEntity promoter = new MchDistributionPromoterEntity();
        promoter.setMchId(1L);
        promoter.setShopId(shopId);
        promoter.setMemberId(10L);
        promoter.setInviteCode("CODE");
        promoter.setStatus(DistributionPromoterStatusEnum.APPROVED.getValue());
        return promoter;
    }

    private MockedConstruction<MchDistributionRelationEntity> mockRelationConstruction() {
        return mockConstructionWithAnswer(MchDistributionRelationEntity.class, invocation -> {
            if ("insert".equals(invocation.getMethod().getName())) {
                return true;
            }
            return CALLS_REAL_METHODS.answer(invocation);
        });
    }
}
