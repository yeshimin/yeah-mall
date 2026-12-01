package com.yeshimin.yeahboot.service;

import com.yeshimin.yeahboot.common.common.exception.BaseException;
import com.yeshimin.yeahboot.data.domain.entity.MemberEntity;
import com.yeshimin.yeahboot.data.domain.entity.MemberGrowthLedgerEntity;
import com.yeshimin.yeahboot.data.domain.entity.MemberLevelEntity;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.repository.MemberGrowthLedgerRepo;
import com.yeshimin.yeahboot.data.repository.MemberLevelRepo;
import com.yeshimin.yeahboot.data.repository.MemberRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberGrowthServiceTest {

    @Mock
    private MemberRepo memberRepo;
    @Mock
    private MemberLevelRepo memberLevelRepo;
    @Mock
    private MemberGrowthLedgerRepo memberGrowthLedgerRepo;
    @InjectMocks
    private MemberGrowthService service;

    @Test
    void orderCompletionAddsGrowthAndUpgradesLevel() {
        MemberEntity member = new MemberEntity();
        member.setId(7L);
        member.setGrowthValue(0L);
        when(memberRepo.findOneByIdForUpdate(7L)).thenReturn(member);
        when(memberGrowthLedgerRepo.existsByBiz("ORDER_COMPLETE", 10L)).thenReturn(false);
        when(memberLevelRepo.findEnabledOrderByMinGrowthDesc())
                .thenReturn(Arrays.asList(level(3L, 100L), level(2L, 50L), level(1L, 0L)));

        OrderEntity order = new OrderEntity();
        order.setId(10L);
        order.setMemberId(7L);
        order.setOrderNo("O10");
        order.setFinalAmount(new BigDecimal("120.00"));

        service.grantForOrderComplete(order);

        assertEquals(120L, member.getGrowthValue());
        assertEquals(3L, member.getLevelId());
        ArgumentCaptor<MemberGrowthLedgerEntity> captor = ArgumentCaptor.forClass(MemberGrowthLedgerEntity.class);
        verify(memberGrowthLedgerRepo).save(captor.capture());
        assertEquals(120L, captor.getValue().getChangeGrowth());
        assertEquals(0L, captor.getValue().getBalanceBefore());
        assertEquals(120L, captor.getValue().getBalanceAfter());
    }

    @Test
    void duplicateOrderCompletionDoesNotApplyAgain() {
        MemberEntity member = new MemberEntity();
        member.setId(7L);
        member.setGrowthValue(120L);
        when(memberRepo.findOneByIdForUpdate(7L)).thenReturn(member);
        when(memberGrowthLedgerRepo.existsByBiz("ORDER_COMPLETE", 10L)).thenReturn(true);

        OrderEntity order = new OrderEntity();
        order.setId(10L);
        order.setMemberId(7L);
        order.setFinalAmount(new BigDecimal("120.00"));

        service.grantForOrderComplete(order);

        assertEquals(120L, member.getGrowthValue());
        verify(memberGrowthLedgerRepo, never()).save(any(MemberGrowthLedgerEntity.class));
    }

    @Test
    void negativeAdjustmentCannotReduceGrowthBelowZero() {
        MemberEntity member = new MemberEntity();
        member.setId(7L);
        member.setGrowthValue(10L);
        when(memberRepo.findOneByIdForUpdate(7L)).thenReturn(member);

        assertThrows(BaseException.class, () -> service.manualAdjust(7L, -20L, "test"));
    }

    private MemberLevelEntity level(Long id, Long minGrowth) {
        MemberLevelEntity level = new MemberLevelEntity();
        level.setId(id);
        level.setMinGrowth(minGrowth);
        return level;
    }
}
