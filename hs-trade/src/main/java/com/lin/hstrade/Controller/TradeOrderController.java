package com.lin.hstrade.Controller;

import com.lin.hstrade.domain.dto.OrderCancelDTO;
import com.lin.hstrade.domain.dto.OrderCreateDTO;
import com.lin.hstrade.domain.dto.OrderPayDTO;
import com.lin.hstrade.domain.dto.OrderPreviewDTO;
import com.lin.hstrade.domain.dto.OrderQueryDTO;
import com.lin.hstrade.domain.dto.OrderRefundDTO;
import com.lin.hstrade.domain.vo.OrderCreateVO;
import com.lin.hstrade.domain.vo.OrderDetailVO;
import com.lin.hstrade.domain.vo.OrderListItemVO;
import com.lin.hstrade.domain.vo.OrderPreviewVO;
import com.lin.hstrade.domain.vo.PayVO;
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
@RequestMapping("/orders")
@RequiredArgsConstructor
@Api(tags = "用户端订单接口")
public class TradeOrderController {

    private final ITradeOrderService tradeOrderService;

    @PostMapping("/preview")
    @ApiOperation("订单预览")
    public ApiResponse<OrderPreviewVO> previewOrder(@Valid @RequestBody OrderPreviewDTO request) {
        // 预览阶段只计算金额和快照，不落库。
        return ApiResponse.success("预览成功", tradeOrderService.previewOrder(request));
    }

    @PostMapping
    @ApiOperation("创建订单")
    public ApiResponse<OrderCreateVO> createOrder(@Valid @RequestBody OrderCreateDTO request) {
        return ApiResponse.success("创建成功", tradeOrderService.createOrder(request));
    }

    @GetMapping("/create-requests/{requestId}")
    @ApiOperation("查询建单请求结果")
    public ApiResponse<OrderCreateVO> getCreateRequestStatus(@PathVariable String requestId) {
        return ApiResponse.success("获取成功", tradeOrderService.getCreateRequestStatus(requestId));
    }

    @GetMapping("/my")
    @ApiOperation("我的订单列表")
    public ApiResponse<PageResult<OrderListItemVO>> queryMyOrders(@Valid OrderQueryDTO request) {
        return ApiResponse.success("获取成功", tradeOrderService.queryMyOrders(request));
    }

    @GetMapping("/{orderId}")
    @ApiOperation("订单详情")
    public ApiResponse<OrderDetailVO> getOrderDetail(@PathVariable Long orderId) {
        return ApiResponse.success("获取成功", tradeOrderService.getOrderDetail(orderId));
    }

    @PostMapping("/{orderId}/pay")
    @ApiOperation("支付订单")
    public ApiResponse<PayVO> payOrder(@PathVariable Long orderId, @Valid @RequestBody OrderPayDTO request) {
        // MOCK 支付只创建支付单，真正成功由回调接口推进订单状态。
        return ApiResponse.success("支付单创建成功", tradeOrderService.payOrder(orderId, request));
    }

    @PostMapping("/{orderId}/cancel")
    @ApiOperation("取消订单")
    public ApiResponse<Void> cancelOrder(@PathVariable Long orderId,
                                         @Valid @RequestBody(required = false) OrderCancelDTO request) {
        tradeOrderService.cancelOrder(orderId, request);
        return ApiResponse.success("取消成功", null);
    }

    @PostMapping("/{orderId}/refund")
    @ApiOperation("申请退款")
    public ApiResponse<RefundVO> applyRefund(@PathVariable Long orderId, @Valid @RequestBody OrderRefundDTO request) {
        return ApiResponse.success("退款申请已提交", tradeOrderService.applyRefund(orderId, request));
    }
}
