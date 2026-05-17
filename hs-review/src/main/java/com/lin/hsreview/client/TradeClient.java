package com.lin.hsreview.client;

import com.lin.hsreview.client.dto.TradeOrderDTO;
import com.lin.hsreview.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "hs-trade", path = "/internal/trade")
public interface TradeClient {

    @GetMapping("/orders/{orderId}")
    ApiResponse<TradeOrderDTO> getOrderDetail(@PathVariable("orderId") Long orderId);
}
