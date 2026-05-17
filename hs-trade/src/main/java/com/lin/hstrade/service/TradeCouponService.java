package com.lin.hstrade.service;

import com.lin.hstrade.client.CouponClient;
import com.lin.hstrade.client.dto.CouponCalculationDTO;
import com.lin.hstrade.client.dto.CouponLockDTO;
import com.lin.hstrade.client.dto.CouponRollbackDTO;
import com.lin.hstrade.client.dto.CouponSelectedCalculateDTO;
import com.lin.hstrade.exception.TradeBizException;
import com.lin.hstrade.exception.TradeErrorCode;
import com.lin.hstrade.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * 负责优惠券试算、锁定、核销和回退。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TradeCouponService {

    private final CouponClient couponClient;

    public CouponCalculationDTO calculateSelectedCoupon(Long userId, Long merchantId, Long userCouponId, BigDecimal totalAmount) {
        CouponSelectedCalculateDTO request = new CouponSelectedCalculateDTO();
        request.setUserId(userId);
        request.setMerchantId(merchantId);
        request.setUserCouponId(userCouponId);
        request.setTotalOrderAmount(totalAmount);
        CouponCalculationDTO calculation = requireCouponResponse(couponClient.calculateSelected(request));
        if (calculation == null) {
            throw TradeErrorCode.REMOTE_SERVICE_ERROR.toException();
        }
        return calculation;
    }

    public void lockCoupon(Long userCouponId, String orderNo) {
        Boolean locked = requireCouponResponse(couponClient.lockCoupon(new CouponLockDTO(userCouponId, orderNo)));
        if (!Boolean.TRUE.equals(locked)) {
            throw TradeErrorCode.REMOTE_SERVICE_ERROR.toException();
        }
    }

    public void consumeCoupon(Long userCouponId, String orderNo) {
        Boolean consumed = requireCouponResponse(couponClient.consumeCoupon(new CouponLockDTO(userCouponId, orderNo)));
        if (!Boolean.TRUE.equals(consumed)) {
            throw TradeErrorCode.REMOTE_SERVICE_ERROR.toException();
        }
    }

    public void rollbackCoupon(String orderNo, String reason) {
        Boolean rolledBack = requireCouponResponse(couponClient.rollbackCoupon(new CouponRollbackDTO(orderNo, reason)));
        if (!Boolean.TRUE.equals(rolledBack)) {
            throw TradeErrorCode.REMOTE_SERVICE_ERROR.toException();
        }
    }

    public void safeRollbackCoupon(String orderNo, String reason) {
        try {
            rollbackCoupon(orderNo, reason);
        } catch (Exception exception) {
            log.warn("订单创建失败后回滚优惠券失败，orderNo={}", orderNo, exception);
        }
    }

    private <T> T requireCouponResponse(ApiResponse<T> response) {
        if (response == null) {
            throw TradeErrorCode.REMOTE_SERVICE_ERROR.toException();
        }
        if (!Objects.equals(response.getCode(), 200)) {
            throw new TradeBizException(mapHttpStatus(response.getCode()), response.getCode(), response.getMessage());
        }
        return response.getData();
    }

    private HttpStatus mapHttpStatus(Integer code) {
        if (code == null) {
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
        int candidate = code >= 1000 ? code / 100 : code;
        return switch (candidate) {
            case 400 -> HttpStatus.BAD_REQUEST;
            case 401 -> HttpStatus.UNAUTHORIZED;
            case 403 -> HttpStatus.FORBIDDEN;
            case 404 -> HttpStatus.NOT_FOUND;
            case 409 -> HttpStatus.CONFLICT;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}
