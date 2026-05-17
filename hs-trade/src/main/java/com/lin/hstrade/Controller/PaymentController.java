package com.lin.hstrade.Controller;

import com.lin.hstrade.domain.dto.PaymentCallbackDTO;
import com.lin.hstrade.response.ApiResponse;
import com.lin.hstrade.service.ITradeOrderService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
@Api(tags = "支付回调接口")
public class PaymentController {

    private final ITradeOrderService tradeOrderService;

    @PostMapping("/callback/{channel}")
    @ApiOperation("支付回调")
    public ApiResponse<Void> paymentCallback(@PathVariable String channel,
                                             @Valid @RequestBody PaymentCallbackDTO request) {
        // 回调按 payNo 幂等处理，重复成功回调不会重复改订单。
        tradeOrderService.handlePaymentCallback(channel, request);
        return ApiResponse.success("回调处理成功", null);
    }
}
