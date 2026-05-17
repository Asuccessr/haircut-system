package com.lin.hstrade.Controller;

import com.lin.hstrade.domain.dto.AdminOrderQueryDTO;
import com.lin.hstrade.domain.dto.AdminRefundApproveDTO;
import com.lin.hstrade.domain.dto.OrderCancelDTO;
import com.lin.hstrade.domain.vo.OrderDetailVO;
import com.lin.hstrade.domain.vo.RefundVO;
import com.lin.hstrade.response.ApiResponse;
import com.lin.hstrade.response.PageResult;
import com.lin.hstrade.service.ITradeOrderService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/orders")
@RequiredArgsConstructor
@Api(tags = "管理端订单接口")
public class AdminTradeOrderController {

    private final ITradeOrderService tradeOrderService;

    @GetMapping
    @ApiOperation("管理端订单列表")
    public ApiResponse<PageResult<OrderDetailVO>> queryAdminOrders(@Valid AdminOrderQueryDTO request) {
        // 管理端接口统一校验 ADMIN 角色。
        return ApiResponse.success("获取成功", tradeOrderService.queryAdminOrders(request));
    }

    @PostMapping("/{orderId}/cancel")
    @ApiOperation("管理员强制取消订单")
    public ApiResponse<Void> cancelByAdmin(@PathVariable Long orderId,
                                           @Valid @RequestBody(required = false) OrderCancelDTO request) {
        tradeOrderService.cancelByAdmin(orderId, request);
        return ApiResponse.success("取消成功", null);
    }

    @PostMapping("/{orderId}/refund/approve")
    @ApiOperation("管理员审核退款")
    public ApiResponse<RefundVO> approveRefund(@PathVariable Long orderId,
                                               @Valid @RequestBody(required = false) AdminRefundApproveDTO request) {
        return ApiResponse.success("退款审核成功", tradeOrderService.approveRefund(orderId, request));
    }
}
