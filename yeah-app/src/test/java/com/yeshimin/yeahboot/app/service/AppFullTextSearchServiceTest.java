package com.yeshimin.yeahboot.app.service;

import com.manticoresearch.client.model.SearchResponse;
import com.manticoresearch.client.model.SearchResponseHits;
import com.yeshimin.yeahboot.app.common.enums.ProductSortEnum;
import com.yeshimin.yeahboot.common.common.consts.FulltextTableConsts;
import com.yeshimin.yeahboot.common.common.properties.ManticoreSearchProperties;
import com.yeshimin.yeahboot.common.service.CacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppFullTextSearchServiceTest {

    @Mock
    private ManticoreSearchProperties properties;
    @Mock
    private CacheService cacheService;
    private AppFullTextSearchService service;

    @BeforeEach
    void setUp() {
        when(properties.isEnabled()).thenReturn(true);
        service = spy(new AppFullTextSearchService(properties, cacheService));
    }

    @Test
    void businessSwitchCanDisableIndexWithoutCallingIt() {
        when(cacheService.get(anyString())).thenReturn("false");

        assertFalse(service.isManticoreEnabled());
        assertThrows(IllegalStateException.class,
                () -> service.searchProduct("shoe", ProductSortEnum.DEFAULT, null, 20));

        verify(service, never()).search(anyString(), anyString(), anyList(), isNull(), anyInt());
    }

    @Test
    void consecutiveFailuresOpenCircuitAndSkipFurtherIndexCalls() {
        when(cacheService.get(anyString())).thenReturn(null);
        doThrow(new IllegalStateException("index unavailable")).when(service)
                .search(eq(FulltextTableConsts.PRODUCT), eq("shoe"), anyList(), isNull(), eq(20));

        for (int attempt = 0; attempt < 3; attempt++) {
            assertThrows(IllegalStateException.class,
                    () -> service.searchProduct("shoe", ProductSortEnum.DEFAULT, null, 20));
        }
        assertThrows(IllegalStateException.class,
                () -> service.searchProduct("shoe", ProductSortEnum.DEFAULT, null, 20));

        verify(service, times(3)).search(eq(FulltextTableConsts.PRODUCT), eq("shoe"), anyList(), isNull(), eq(20));
    }

    @Test
    void successfulSearchIsAccepted() {
        when(cacheService.get(anyString())).thenReturn(null);
        SearchResponse response = new SearchResponse();
        response.setHits(new SearchResponseHits());
        doReturn(response).when(service).search(eq(FulltextTableConsts.PRODUCT), eq("shoe"), anyList(), isNull(), eq(20));

        assertDoesNotThrow(() -> service.searchProduct("shoe", ProductSortEnum.DEFAULT, null, 20));

        verify(service).search(eq(FulltextTableConsts.PRODUCT), eq("shoe"), anyList(), isNull(), eq(20));
    }
}
