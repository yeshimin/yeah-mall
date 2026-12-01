package com.yeshimin.yeahboot.app.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "App端-模拟支付结果")
public class MockPayVo {

    @Schema(description = "模拟支付是否可用")
    private boolean mockPayment;

    @Schema(description = "真实H5支付是否启用")
    private boolean h5Payment;

    @Schema(description = "订单ID")
    private Long orderId;

    @Schema(description = "支付是否成功")
    private boolean paySuccess;

    @Schema(description = "实付金额")
    private BigDecimal payAmount;
}
