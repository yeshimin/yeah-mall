package com.yeshimin.yeahboot.admin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yeshimin.yeahboot.admin.service.AdminOrderService;
import com.yeshimin.yeahboot.common.common.enums.SysLogCategoryEnum;
import com.yeshimin.yeahboot.common.common.log.SysLog;
import com.yeshimin.yeahboot.common.controller.base.CrudController;
import com.yeshimin.yeahboot.common.domain.base.R;
import com.yeshimin.yeahboot.data.domain.dto.OrderExportQueryDto;
import com.yeshimin.yeahboot.data.domain.entity.OrderEntity;
import com.yeshimin.yeahboot.data.mapper.OrderMapper;
import com.yeshimin.yeahboot.data.repository.OrderRepo;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 平台订单查询与只读导出。 */
@RestController
@RequestMapping("/admin/order")
public class AdminOrderController extends CrudController<OrderMapper, OrderEntity, OrderRepo> {

    private final AdminOrderService service;

    public AdminOrderController(OrderRepo repo, AdminOrderService service) {
        super(repo);
        this.service = service;
    }

    @PreAuthorize("@pms.hasPermission('mall:order:query')")
    @GetMapping("/query")
    public R<IPage<OrderEntity>> query(Page<OrderEntity> page, @ModelAttribute OrderExportQueryDto query) {
        return R.ok(service.query(page, query));
    }

    @PreAuthorize("@pms.hasPermission('mall:order:export')")
    @SysLog(value = "导出平台订单对账", category = SysLogCategoryEnum.DATA)
    @GetMapping("/export")
    public void export(@ModelAttribute OrderExportQueryDto query, HttpServletResponse response) throws IOException {
        service.export(response, query);
    }
}
