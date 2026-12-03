package com.yeshimin.yeahboot.app.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.manticoresearch.client.ApiClient;
import com.manticoresearch.client.ApiException;
import com.manticoresearch.client.api.SearchApi;
import com.manticoresearch.client.model.SearchQuery;
import com.manticoresearch.client.model.SearchRequest;
import com.manticoresearch.client.model.SearchResponse;
import com.yeshimin.yeahboot.app.common.enums.ProductSortEnum;
import com.yeshimin.yeahboot.common.common.consts.FulltextTableConsts;
import com.yeshimin.yeahboot.common.common.properties.ManticoreSearchProperties;
import com.yeshimin.yeahboot.common.service.CacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class AppFullTextSearchService {

    private static final String ENABLED_CACHE_KEY = "app:product:search:manticore-enabled";
    private static final int CONNECT_TIMEOUT_MS = 500;
    private static final int READ_TIMEOUT_MS = 1000;
    private static final int FAILURE_THRESHOLD = 3;
    private static final long CIRCUIT_COOLDOWN_NANOS = TimeUnit.SECONDS.toNanos(30L);

    private final ManticoreSearchProperties properties;
    private final CacheService cacheService;
    private final AtomicInteger consecutiveFailures = new AtomicInteger();
    private volatile long circuitOpenedAtNanos;

    /**
     * 搜索商品；业务开关关闭、短超时或连续失败时直接交由调用方降级SQL。
     */
    public SearchResponse searchProduct(String keyword, ProductSortEnum sortEnum, String scrollToken, Integer size) {
        if (!this.isManticoreEnabled() || this.isCircuitOpen()) {
            throw new IllegalStateException("商品全文检索当前不可用");
        }
        try {
            SearchResponse response = this.doSearchProduct(keyword, sortEnum, scrollToken, size);
            if (response == null || response.getHits() == null || Boolean.TRUE.equals(response.getTimedOut())) {
                throw new IllegalStateException("商品全文检索返回无效结果");
            }
            this.resetCircuitBreaker();
            return response;
        } catch (RuntimeException exception) {
            this.recordFailure();
            throw exception;
        }
    }

    /**
     * 业务层动态开关，缓存为空时默认启用；缓存异常时安全降级SQL。
     */
    public void setManticoreEnabled(boolean enabled) {
        cacheService.set(ENABLED_CACHE_KEY, Boolean.toString(enabled));
        this.resetCircuitBreaker();
    }

    public boolean isManticoreEnabled() {
        if (!properties.isEnabled()) {
            return false;
        }
        try {
            String value = cacheService.get(ENABLED_CACHE_KEY);
            return value == null || Boolean.parseBoolean(value);
        } catch (RuntimeException exception) {
            log.warn("商品全文检索开关读取失败，降级查询业务库", exception);
            return false;
        }
    }

    public void resetCircuitBreaker() {
        this.consecutiveFailures.set(0);
        this.circuitOpenedAtNanos = 0L;
    }

    private boolean isCircuitOpen() {
        long openedAt = this.circuitOpenedAtNanos;
        if (openedAt == 0L) {
            return false;
        }
        if (System.nanoTime() - openedAt >= CIRCUIT_COOLDOWN_NANOS) {
            this.resetCircuitBreaker();
            return false;
        }
        return true;
    }

    private void recordFailure() {
        if (this.consecutiveFailures.incrementAndGet() >= FAILURE_THRESHOLD) {
            this.circuitOpenedAtNanos = System.nanoTime();
        }
    }

    private SearchResponse doSearchProduct(String keyword, ProductSortEnum sortEnum, String scrollToken, Integer size) {
        // 处理排序逻辑
        List<Object> sort = new ArrayList<>();
        if (sortEnum == ProductSortEnum.SALES_ASC) {
            Map<String, Object> sortItem = new HashMap<>(1);
            Map<String, Object> orderItem = new HashMap<>(1);
            orderItem.put("order", "asc");
            sortItem.put("sales", orderItem);
            sort.add(sortItem);
        } else if (sortEnum == ProductSortEnum.SALES_DESC) {
            Map<String, Object> sortItem = new HashMap<>(1);
            Map<String, Object> orderItem = new HashMap<>(1);
            orderItem.put("order", "desc");
            sortItem.put("sales", orderItem);
            sort.add(sortItem);
        } else if (sortEnum == ProductSortEnum.PRICE_ASC) {
            Map<String, Object> sortItem = new HashMap<>(1);
            Map<String, Object> orderItem = new HashMap<>(1);
            orderItem.put("order", "asc");
            sortItem.put("sku_min_price", orderItem);
            sort.add(sortItem);
        } else if (sortEnum == ProductSortEnum.PRICE_DESC) {
            Map<String, Object> sortItem = new HashMap<>(1);
            Map<String, Object> orderItem = new HashMap<>(1);
            orderItem.put("order", "desc");
            sortItem.put("sku_max_price", orderItem);
            sort.add(sortItem);
        }
        // 添加一个id排序，用户满足滚动分页
        Map<String, Object> idSortItem = new HashMap<>(1);
        Map<String, Object> idOrderItem = new HashMap<>(1);
        idOrderItem.put("order", "asc");
        idSortItem.put("id", idOrderItem);
        sort.add(idSortItem);

        return this.search(FulltextTableConsts.PRODUCT, keyword, sort, scrollToken, size);
    }

    // ================================================================================

    /**
     * search
     */
    public SearchResponse search(String tableName, String queryString, List<Object> sort, String scrollToken,
                                 Integer size) {
        ApiClient client = this.newClient();


        SearchRequest searchRequest = new SearchRequest();
        searchRequest.table(tableName);
        // 搜索关键词
        if (StrUtil.isNotBlank(queryString)) {
            SearchQuery searchQuery = new SearchQuery();
            searchQuery.setQueryString(queryString);
            searchRequest.query(searchQuery);
        }
        // 按需排序
        if (CollUtil.isNotEmpty(sort)) {
            searchRequest.sort(sort);
        }
        // 一定要显示置空，否则滚动分页逻辑会失效，具体原因暂时未知
        searchRequest.aggs(null);

        // 滚动排序逻辑
        Map<String, Object> options = new HashMap<>();
        // 如果 scrollToken 不为空，则使用它，继续滚动分页
        if (StrUtil.isNotBlank(scrollToken)) {
            options.put("scroll", scrollToken);
        }
        // 如果 scrollToken 为空，则使用 scroll=true，初始化滚动分页
        else {
            options.put("scroll", true);
        }
        searchRequest.options(options);
        // 分页大小
        if (size != null) {
            searchRequest.limit(size);
        }

        SearchApi searchApi = new SearchApi(client);

        try {
            SearchResponse response = searchApi.search(searchRequest);
            log.debug("Search response: {}", response);
            return response;
        } catch (ApiException e) {
            this.printError(e);
            throw new RuntimeException(e);
        }
    }

    // ================================================================================

    private ApiClient newClient() {
        ApiClient client = new ApiClient();
        client.setBasePath(properties.getBasePath());
        client.setConnectTimeout(CONNECT_TIMEOUT_MS);
        client.setReadTimeout(READ_TIMEOUT_MS);
        return client;
    }

    private void printError(ApiException e) {
        log.error("Exception when calling Api function: {}, Status code: {}, Reason: {}, Response headers: {}",
                e.getMessage(), e.getCode(), e.getResponseBody(), e.getResponseHeaders());
    }
}
