package com.lin.hstrade.Controller;

import com.lin.hstrade.domain.dto.MerchantOrderQueryDTO;
import com.lin.hstrade.domain.dto.OrderCompleteDTO;
import com.lin.hstrade.domain.dto.OrderConfirmDTO;
import com.lin.hstrade.domain.dto.OrderServeDTO;
import com.lin.hstrade.domain.vo.MerchantOrderListItemVO;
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
@RequestMapping("/merchant/orders")
@RequiredArgsConstructor
@Api(tags = "商户端订单接口")
public class MerchantTradeOrderController {

    private final ITradeOrderService tradeOrderService;

    @GetMapping
    @ApiOperation("商户订单列表")
    public ApiResponse<PageResult<MerchantOrderListItemVO>> queryMerchantOrders(@Valid MerchantOrderQueryDTO request) {
        // 商户端只读取当前登录商户名下订单。
        return ApiResponse.success("获取成功", tradeOrderService.queryMerchantOrders(request));
    }

    @PostMapping("/{orderId}/confirm")
    @ApiOperation("商户确认订单")
    public ApiResponse<Void> confirmOrder(@PathVariable Long orderId,
                                          @Valid @RequestBody(required = false) OrderConfirmDTO request) {
        tradeOrderService.confirmOrder(orderId, request);
        return ApiResponse.success("确认成功", null);
    }

    @PostMapping("/{orderId}/serve")
    @ApiOperation("开始服务")
    public ApiResponse<Void> serveOrder(@PathVariable Long orderId,
                                        @Valid @RequestBody(required = false) OrderServeDTO request) {
        tradeOrderService.serveOrder(orderId, request);
        return ApiResponse.success("操作成功", null);
    }

    @PostMapping("/{orderId}/complete")
    @ApiOperation("完成订单")
    public ApiResponse<Void> completeOrder(@PathVariable Long orderId,
                                           @Valid @RequestBody(required = false) OrderCompleteDTO request) {
        tradeOrderService.completeOrder(orderId, request);
        return ApiResponse.success("完成成功", null);
    }
}
