package com.yeshimin.yeahboot.admin.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.data.domain.dto.OrderExportQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.service.OrderExportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminOrderService {

    private final OrderExportService orderExportService;

    public IPage<OrderEntity> query(Page<OrderEntity> page, OrderExportQueryDto query) {
        return orderExportService.page(query, page);
    }

    public void export(HttpServletResponse response, OrderExportQueryDto query) throws IOException {
        orderExportService.export(response, query, true);
    }
}
