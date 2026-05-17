package com.lin.hstrade.client;

import com.lin.hstrade.client.dto.CouponCalculationDTO;
import com.lin.hstrade.client.dto.CouponLockDTO;
import com.lin.hstrade.client.dto.CouponRollbackDTO;
import com.lin.hstrade.client.dto.CouponSelectedCalculateDTO;
import com.lin.hstrade.response.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "hs-coupon", path = "/internal/coupons")
public interface CouponClient {

    @PostMapping("/calculate-selected")
    ApiResponse<CouponCalculationDTO> calculateSelected(@RequestBody CouponSelectedCalculateDTO request);

    @PutMapping("/lock")
    ApiResponse<Boolean> lockCoupon(@RequestBody CouponLockDTO request);

    @PutMapping("/consume")
    ApiResponse<Boolean> consumeCoupon(@RequestBody CouponLockDTO request);

    @PutMapping("/rollback")
    ApiResponse<Boolean> rollbackCoupon(@RequestBody CouponRollbackDTO request);
}
