package com.yeshimin.yeahboot.data.repository;

import com.yeshimin.yeahboot.data.domain.entity.MchDistributionEventEntity;
import com.yeshimin.yeahboot.data.mapper.MchDistributionEventMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MchDistributionEventRepoTest {

    @Mock
    private MchDistributionEventMapper mapper;

    private MchDistributionEventRepo repo;

    @BeforeEach
    void setUp() {
        repo = new MchDistributionEventRepo();
        ReflectionTestUtils.setField(repo, "baseMapper", mapper);
    }

    @Test
    void insertIdempotentAssignsIdAndDelegatesToInsertIgnore() {
        MchDistributionEventEntity event = new MchDistributionEventEntity();
        when(mapper.insertIgnore(event)).thenReturn(1);

        assertTrue(repo.insertIdempotent(event));

        assertNotNull(event.getId());
        verify(mapper).insertIgnore(event);
    }

    @Test
    void insertIdempotentReturnsFalseWhenBusinessKeyIsIgnored() {
        MchDistributionEventEntity event = new MchDistributionEventEntity();
        event.setId(1L);
        when(mapper.insertIgnore(event)).thenReturn(0);

        assertFalse(repo.insertIdempotent(event));

        verify(mapper).insertIgnore(event);
    }
}
