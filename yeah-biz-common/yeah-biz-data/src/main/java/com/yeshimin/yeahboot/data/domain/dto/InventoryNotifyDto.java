package com.yeshimin.yeahboot.data.domain.dto;

import lombok.Data;

import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

/**
 * 平台通知店铺核查库存。
 */
@Data
public class InventoryNotifyDto {

    @NotNull(message = "店铺ID不能为空")
    private Long shopId;

    @Size(max = 500, message = "通知备注不能超过500个字符")
    private String remark;
}
