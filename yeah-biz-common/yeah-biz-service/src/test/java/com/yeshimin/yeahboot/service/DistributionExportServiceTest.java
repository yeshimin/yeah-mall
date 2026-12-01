package com.yeshimin.yeahboot.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.domain.entity.MchDistributionCommissionEntity;
import com.yeshimin.yeahboot.data.repository.MchDistributionCommissionRepo;
import com.yeshimin.yeahboot.data.repository.MchDistributionPayoutRepo;
import com.yeshimin.yeahboot.data.repository.MemberRepo;
import com.yeshimin.yeahboot.data.repository.ShopRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class DistributionExportServiceTest {

    @Mock private MchDistributionCommissionRepo commissionRepo;
    @Mock private MchDistributionPayoutRepo payoutRepo;
    @Mock private ShopRepo shopRepo;
    @Mock private MemberRepo memberRepo;
    @InjectMocks private DistributionExportService service;

    @Test
    void merchantExportRequiresShopScopeAndStableOrdering() {
        assertThrows(BaseException.class, () -> service.commissionWrapper(null, null, null, null, null, null, false));
        assertThrows(BaseException.class, () -> service.payoutWrapper(null, null, null, null, null, false));
        QueryWrapper<MchDistributionCommissionEntity> wrapper =
                service.commissionWrapper(9L, null, "available", null, null, null, false);
        wrapper.orderByAsc("create_time", "id");
        String sql = wrapper.getSqlSegment();
        assertTrue(sql.contains("shop_id"));
        assertTrue(sql.contains("available_time"));
        assertTrue(sql.contains("ORDER BY create_time ASC,id ASC"));
        assertTrue(service.commissionWrapper(null, null, null, null, null, null, true).getSqlSelect().contains("base_amount"));
    }

    @Test
    void payoutProjectionExcludesProofAndTransaction() {
        String select = service.payoutWrapper(9L, null, null,
                LocalDateTime.of(2026, 1, 1, 0, 0), null, false).getSqlSelect();
        assertTrue(select.contains("paid_time"));
        org.junit.jupiter.api.Assertions.assertFalse(select.contains("proof"));
        org.junit.jupiter.api.Assertions.assertFalse(select.contains("transaction_no"));
    }
}
