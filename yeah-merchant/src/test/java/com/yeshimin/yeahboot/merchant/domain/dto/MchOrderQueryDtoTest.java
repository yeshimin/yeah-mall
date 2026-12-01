package com.yeshimin.yeahboot.merchant.domain.dto;

import com.yeshimin.yeahboot.common.common.exception.BaseException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MchOrderQueryDtoTest {

    @Test
    void expandsLegacyDatesToWholeDaysForListAndExport() {
        MchOrderQueryDto query = new MchOrderQueryDto();
        query.setCreateTime(new String[]{"2026-11-01", "2026-11-30"});
        query.setPaySuccessTime(new String[]{"2026-11-02 08:30:00", "2026-11-03 09:45:00"});

        query.normalizeDateRanges();

        assertEquals(LocalDateTime.of(2026, 11, 1, 0, 0), query.getCreateTimeStart());
        assertEquals(LocalDateTime.of(2026, 11, 30, 23, 59, 59), query.getCreateTimeEnd());
        assertEquals(LocalDateTime.of(2026, 11, 2, 8, 30), query.getPaySuccessTimeStart());
        assertEquals(LocalDateTime.of(2026, 11, 3, 9, 45), query.getPaySuccessTimeEnd());
    }

    @Test
    void prefersExplicitDateTimeParametersOverLegacyValues() {
        MchOrderQueryDto query = new MchOrderQueryDto();
        query.setCreateTime(new String[]{"2026-10-01", "2026-10-02"});
        query.setCreateTimeStart(LocalDateTime.of(2026, 11, 1, 12, 0));
        query.setCreateTimeEnd(LocalDateTime.of(2026, 11, 2, 13, 0));

        query.normalizeDateRanges();

        assertEquals(LocalDateTime.of(2026, 11, 1, 12, 0), query.getCreateTimeStart());
        assertEquals(LocalDateTime.of(2026, 11, 2, 13, 0), query.getCreateTimeEnd());
        assertNull(query.getPaySuccessTimeStart());
        assertNull(query.getPaySuccessTimeEnd());
    }

    @Test
    void rejectsIncompleteAndReversedRanges() {
        MchOrderQueryDto incomplete = new MchOrderQueryDto();
        incomplete.setCreateTimeStart(LocalDateTime.of(2026, 11, 1, 0, 0));
        assertThrows(BaseException.class, incomplete::normalizeDateRanges);

        MchOrderQueryDto reversed = new MchOrderQueryDto();
        reversed.setCreateTime(new String[]{"2026-11-02", "2026-11-01"});
        assertThrows(BaseException.class, reversed::normalizeDateRanges);
    }

    @Test
    void rejectsMalformedLegacyValuesInsteadOfDroppingTheFilter() {
        MchOrderQueryDto query = new MchOrderQueryDto();
        query.setPaySuccessTime(new String[]{"not-a-date", "2026-11-30"});

        assertThrows(BaseException.class, query::normalizeDateRanges);
    }

    @Test
    void rejectsImpossibleCalendarDates() {
        MchOrderQueryDto query = new MchOrderQueryDto();
        query.setCreateTime(new String[]{"2026-02-30", "2026-03-01"});

        assertThrows(BaseException.class, query::normalizeDateRanges);
    }
}
