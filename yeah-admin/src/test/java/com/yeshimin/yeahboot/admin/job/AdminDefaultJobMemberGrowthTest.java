package com.yeshimin.yeahboot.admin.job;

import com.yeshimin.yeahboot.common.service.CacheService;
import com.yeshimin.yeahboot.data.common.enums.CompensationJobEnum;
import com.yeshimin.yeahboot.service.CompensationLogService;
import com.yeshimin.yeahboot.service.MemberGrowthReleaseService;
import com.yeshimin.yeahboot.service.MemberGrowthReleaseService.ReleaseItem;
import com.yeshimin.yeahboot.service.MemberGrowthReleaseService.ReleaseStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminDefaultJobMemberGrowthTest {

    @Mock
    private CacheService cacheService;
    @Mock
    private CompensationLogService compensationLogService;
    @Mock
    private MemberGrowthReleaseService memberGrowthReleaseService;
    @InjectMocks
    private AdminDefaultJob job;

    @Test
    void dailyTaskLogsPerOrderOutcomesAndRunSummary() throws Exception {
        RuntimeException error = new IllegalStateException("ledger unavailable");
        when(cacheService.executeLua(anyString(), anyList(), anyList())).thenReturn(1L, 0L);
        when(compensationLogService.newRunId()).thenReturn("growth-run");
        when(memberGrowthReleaseService.releaseDueOrders(any(Runnable.class))).thenReturn(Arrays.asList(
                new ReleaseItem(1L, ReleaseStatus.SUCCESS, "订单成长值已发放", null, 5L),
                new ReleaseItem(2L, ReleaseStatus.FAILED, "订单成长值发放失败", error, 8L),
                new ReleaseItem(3L, ReleaseStatus.SKIPPED, "状态不符合发放条件", null, 2L)));

        job.releaseMemberGrowth();

        verify(compensationLogService).recordSuccess(eq(CompensationJobEnum.MEMBER_GROWTH_RELEASE),
                eq("growth-run"), eq("ORDER"), eq("1"), eq("订单成长值已发放"), eq(5L));
        verify(compensationLogService).recordFailure(eq(CompensationJobEnum.MEMBER_GROWTH_RELEASE),
                eq("growth-run"), eq("ORDER"), eq("2"), eq("订单成长值发放失败"), eq(error), eq(8L));
        verify(compensationLogService).recordSkipped(eq(CompensationJobEnum.MEMBER_GROWTH_RELEASE),
                eq("growth-run"), eq("ORDER"), eq("3"), eq("状态不符合发放条件"), eq(2L));
        verify(compensationLogService).recordRun(eq(CompensationJobEnum.MEMBER_GROWTH_RELEASE),
                eq("growth-run"), eq(3), eq(1), eq(1), eq(1), anyLong());
        verify(memberGrowthReleaseService).releaseDueOrders(any(Runnable.class));
    }

    @Test
    void growthTaskRenewsLockWhileScanning() {
        when(cacheService.executeLua(anyString(), anyList(), anyList())).thenReturn(1L, 1L, 0L);
        when(memberGrowthReleaseService.releaseDueOrders(any(Runnable.class))).thenAnswer(invocation -> {
            invocation.<Runnable>getArgument(0).run();
            return Collections.emptyList();
        });

        job.releaseMemberGrowth();

        verify(cacheService, times(3)).executeLua(anyString(), anyList(), anyList());
    }

    @Test
    void taskDoesNotRunWhenDistributedLockIsNotAcquired() {
        when(cacheService.executeLua(anyString(), anyList(), anyList())).thenReturn(0L);

        job.releaseMemberGrowth();

        verify(memberGrowthReleaseService, never()).releaseDueOrders(any(Runnable.class));
        verify(compensationLogService, never()).recordRun(eq(CompensationJobEnum.MEMBER_GROWTH_RELEASE),
                anyString(), anyInt(), anyInt(), anyInt(), anyInt(), anyLong());
    }

    @Test
    void growthReleaseTaskIsScheduledDaily() throws Exception {
        Scheduled scheduled = AdminDefaultJob.class.getMethod("releaseMemberGrowth").getAnnotation(Scheduled.class);

        assertEquals("0 30 2 * * ?", scheduled.cron());
    }
}
