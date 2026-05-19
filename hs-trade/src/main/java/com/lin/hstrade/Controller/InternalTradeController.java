package com.lin.hstrade.Controller;

import com.lin.hstrade.domain.vo.InternalAppointmentOrderVO;
import com.lin.hstrade.domain.vo.InternalTradeOrderVO;
import com.lin.hstrade.response.ApiResponse;
import com.lin.hstrade.service.ITradeOrderService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/internal/trade")
@RequiredArgsConstructor
@Api(tags = "交易内部接口")
public class InternalTradeController {

    private final ITradeOrderService tradeOrderService;

    @GetMapping("/orders/{orderId}")
    @ApiOperation("评价模块查询订单快照")
    public ApiResponse<InternalTradeOrderVO> getOrderDetail(@PathVariable Long orderId) {
        // 供评价模块校验订单是否完成，并获取服务和商户快照。
        return ApiResponse.success("获取成功", tradeOrderService.getInternalOrderDetail(orderId));
    }

    @PostMapping("/orders/by-appointments")
    @ApiOperation("预约模块批量查询预约关联订单摘要")
    public ApiResponse<Map<Long, InternalAppointmentOrderVO>> queryOrdersByAppointmentIds(@RequestBody(required = false) List<Long> appointmentIds) {
        return ApiResponse.success("获取成功", tradeOrderService.queryInternalOrdersByAppointmentIds(appointmentIds));
    }
}
