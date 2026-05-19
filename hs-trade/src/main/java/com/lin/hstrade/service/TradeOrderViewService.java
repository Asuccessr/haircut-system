package com.lin.hstrade.service;

import com.lin.hstrade.client.dto.CouponCalculationDTO;
import com.lin.hstrade.domain.po.TradeOrder;
import com.lin.hstrade.domain.po.TradeOrderItem;
import com.lin.hstrade.domain.po.TradePaymentRecord;
import com.lin.hstrade.domain.po.TradeRefundRecord;
import com.lin.hstrade.domain.vo.InternalAppointmentOrderVO;
import com.lin.hstrade.domain.vo.InternalTradeOrderVO;
import com.lin.hstrade.domain.vo.MerchantOrderListItemVO;
import com.lin.hstrade.domain.vo.OrderCreateVO;
import com.lin.hstrade.domain.vo.OrderDetailVO;
import com.lin.hstrade.domain.vo.OrderListItemVO;
import com.lin.hstrade.domain.vo.OrderPreviewVO;
import com.lin.hstrade.domain.vo.PayVO;
import com.lin.hstrade.domain.vo.RefundVO;
import com.lin.hstrade.exception.TradeErrorCode;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * 负责交易相关 VO 的组装。
 */
@Service
public class TradeOrderViewService {

    public OrderPreviewVO toPreviewVO(TradeSnapshot snapshot, CouponCalculationDTO couponCalculation) {
        BigDecimal totalAmount = snapshot.service().getPrice();
        BigDecimal discountAmount = couponCalculation == null ? BigDecimal.ZERO : couponCalculation.getDiscountAmount();
        BigDecimal payableAmount = couponCalculation == null ? totalAmount : couponCalculation.getActualPayAmount();
        return OrderPreviewVO.builder()
                .appointmentId(snapshot.appointment().getAppointmentId())
                .serviceId(snapshot.service().getServiceId())
                .merchantId(snapshot.service().getMerchantId())
                .serviceName(snapshot.service().getServiceName())
                .coverUrl(snapshot.service().getCoverUrl())
                .categoryId(snapshot.service().getCategoryId())
                .price(snapshot.service().getPrice())
                .duration(snapshot.service().getDuration())
                .supportHomeService(snapshot.service().getSupportHomeService())
                .appointmentDate(snapshot.appointment().getAppointmentDate())
                .startTime(snapshot.appointment().getStartTime())
                .endTime(snapshot.appointment().getEndTime())
                .totalAmount(totalAmount)
                .discountAmount(discountAmount)
                .payableAmount(payableAmount)
                .build();
    }

    public OrderCreateVO toCreateVO(TradeOrder order) {
        return OrderCreateVO.builder()
                .accepted(true)
                .orderId(order.getId())
                .orderNo(order.getOrderNo())
                .status(order.getStatus())
                .build();
    }

    /**
     * 组装异步受理结果，供秒杀建单接口和轮询接口复用。
     */
    public OrderCreateVO toAcceptedCreateVO(String requestId, String requestStatus, String message) {
        return OrderCreateVO.builder()
                .accepted(true)
                .requestId(requestId)
                .requestStatus(requestStatus)
                .message(message)
                .build();
    }

    public OrderListItemVO toListItemVO(TradeOrder order) {
        return OrderListItemVO.builder()
                .orderId(order.getId())
                .orderNo(order.getOrderNo())
                .merchantId(order.getMerchantId())
                .appointmentId(order.getAppointmentId())
                .payableAmount(order.getPayableAmount())
                .paidAmount(order.getPaidAmount())
                .status(order.getStatus())
                .payDeadline(order.getPayDeadline())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }

    public MerchantOrderListItemVO toMerchantListItemVO(TradeOrder order, TradeOrderItem item) {
        TradeOrderItem requiredItem = requireItem(item);
        return MerchantOrderListItemVO.builder()
                .orderId(order.getId())
                .orderNo(order.getOrderNo())
                .userId(order.getUserId())
                .appointmentId(order.getAppointmentId())
                .payableAmount(order.getPayableAmount())
                .paidAmount(order.getPaidAmount())
                .status(order.getStatus())
                .appointmentDate(requiredItem.getAppointmentDate())
                .startTime(requiredItem.getStartTime())
                .endTime(requiredItem.getEndTime())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }

    public OrderDetailVO toDetailVO(TradeOrder order, TradeOrderItem item) {
        TradeOrderItem requiredItem = requireItem(item);
        return OrderDetailVO.builder()
                .orderId(order.getId())
                .orderNo(order.getOrderNo())
                .userId(order.getUserId())
                .merchantId(order.getMerchantId())
                .appointmentId(order.getAppointmentId())
                .totalAmount(order.getTotalAmount())
                .discountAmount(order.getDiscountAmount())
                .payableAmount(order.getPayableAmount())
                .paidAmount(order.getPaidAmount())
                .status(order.getStatus())
                .couponId(order.getCouponId())
                .payDeadline(order.getPayDeadline())
                .userRemark(order.getUserRemark())
                .cancelledReason(order.getCancelledReason())
                .cancelledBy(order.getCancelledBy())
                .completedTime(order.getCompletedTime())
                .closedTime(order.getClosedTime())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .serviceId(requiredItem.getServiceId())
                .serviceName(requiredItem.getServiceName())
                .coverUrl(requiredItem.getCoverUrl())
                .categoryId(requiredItem.getCategoryId())
                .price(requiredItem.getPrice())
                .duration(requiredItem.getDuration())
                .quantity(requiredItem.getQuantity())
                .supportHomeService(requiredItem.getSupportHomeService())
                .appointmentDate(requiredItem.getAppointmentDate())
                .startTime(requiredItem.getStartTime())
                .endTime(requiredItem.getEndTime())
                .build();
    }

    public PayVO toPayVO(TradePaymentRecord payment) {
        return PayVO.builder()
                .payNo(payment.getPayNo())
                .payAmount(payment.getPayAmount())
                .payChannel(payment.getPayChannel())
                .payStatus(payment.getPayStatus())
                .mockPayUrl("mock://pay/success?payNo=" + payment.getPayNo())
                .build();
    }

    public RefundVO toRefundVO(TradeRefundRecord refund) {
        return RefundVO.builder()
                .refundNo(refund.getRefundNo())
                .refundAmount(refund.getRefundAmount())
                .refundStatus(refund.getRefundStatus())
                .build();
    }

    public InternalTradeOrderVO toInternalTradeOrderVO(TradeOrder order, TradeOrderItem item) {
        TradeOrderItem requiredItem = requireItem(item);
        return InternalTradeOrderVO.builder()
                .orderId(order.getId())
                .orderNo(order.getOrderNo())
                .userId(order.getUserId())
                .merchantId(order.getMerchantId())
                .serviceId(requiredItem.getServiceId())
                .status(order.getStatus())
                .completedTime(order.getCompletedTime())
                .serviceName(requiredItem.getServiceName())
                .coverUrl(requiredItem.getCoverUrl())
                .build();
    }

    public InternalAppointmentOrderVO toInternalAppointmentOrderVO(TradeOrder order) {
        return InternalAppointmentOrderVO.builder()
                .orderId(order.getId())
                .appointmentId(order.getAppointmentId())
                .orderNo(order.getOrderNo())
                .status(order.getStatus())
                .build();
    }

    private TradeOrderItem requireItem(TradeOrderItem item) {
        if (item == null) {
            throw TradeErrorCode.ORDER_NOT_FOUND.toException();
        }
        return item;
    }
}
