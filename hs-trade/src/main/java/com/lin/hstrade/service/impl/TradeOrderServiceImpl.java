package com.lin.hstrade.service.impl;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.hstrade.client.dto.CouponCalculationDTO;
import com.lin.hstrade.client.dto.UserCurrentInfoDTO;
import com.lin.hstrade.domain.dto.AdminOrderQueryDTO;
import com.lin.hstrade.domain.dto.AdminRefundApproveDTO;
import com.lin.hstrade.domain.dto.MerchantOrderQueryDTO;
import com.lin.hstrade.domain.dto.OrderCancelDTO;
import com.lin.hstrade.domain.dto.OrderCompleteDTO;
import com.lin.hstrade.domain.dto.OrderConfirmDTO;
import com.lin.hstrade.domain.dto.OrderCreateDTO;
import com.lin.hstrade.domain.dto.OrderPayDTO;
import com.lin.hstrade.domain.dto.OrderPreviewDTO;
import com.lin.hstrade.domain.dto.OrderQueryDTO;
import com.lin.hstrade.domain.dto.OrderRefundDTO;
import com.lin.hstrade.domain.dto.OrderServeDTO;
import com.lin.hstrade.domain.dto.PaymentCallbackDTO;
import com.lin.hstrade.domain.po.TradeOrder;
import com.lin.hstrade.domain.po.TradeOrderItem;
import com.lin.hstrade.domain.po.TradePaymentRecord;
import com.lin.hstrade.domain.po.TradeRefundRecord;
import com.lin.hstrade.domain.vo.InternalTradeOrderVO;
import com.lin.hstrade.domain.vo.MerchantOrderListItemVO;
import com.lin.hstrade.domain.vo.OrderCreateVO;
import com.lin.hstrade.domain.vo.OrderDetailVO;
import com.lin.hstrade.domain.vo.OrderListItemVO;
import com.lin.hstrade.domain.vo.OrderPreviewVO;
import com.lin.hstrade.domain.vo.PayVO;
import com.lin.hstrade.domain.vo.RefundVO;
import com.lin.hstrade.enums.OperatorType;
import com.lin.hstrade.enums.OrderAction;
import com.lin.hstrade.enums.OrderStatus;
import com.lin.hstrade.enums.PayChannel;
import com.lin.hstrade.exception.TradeErrorCode;
import com.lin.hstrade.mapper.TradeOrderMapper;
import com.lin.hstrade.response.PageResult;
import com.lin.hstrade.service.ITradeOrderItemService;
import com.lin.hstrade.service.ITradeOrderLogService;
import com.lin.hstrade.service.ITradeOrderService;
import com.lin.hstrade.service.ITradePaymentRecordService;
import com.lin.hstrade.service.ITradeRefundRecordService;
import com.lin.hstrade.service.TradeAuthService;
import com.lin.hstrade.service.TradeCouponService;
import com.lin.hstrade.service.TradeOrderViewService;
import com.lin.hstrade.service.TradeSnapshot;
import com.lin.hstrade.service.TradeSnapshotService;
import com.lin.hstrade.util.TradeNoGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 交易订单服务实现类，负责订单全生命周期的流程编排。
 */
@Service
@RequiredArgsConstructor
public class TradeOrderServiceImpl extends ServiceImpl<TradeOrderMapper, TradeOrder> implements ITradeOrderService {

    private static final String CREATE_LOCK_PREFIX = "trade:create:";
    private static final long CREATE_LOCK_SECONDS = 10L;
    private static final Integer NOT_DELETED = 0;

    private final TradeAuthService authService;
    private final TradeSnapshotService snapshotService;
    private final TradeCouponService couponService;
    private final TradeOrderViewService orderViewService;
    private final TradeNoGenerator tradeNoGenerator;
    private final StringRedisTemplate stringRedisTemplate;
    private final ITradeOrderItemService orderItemService;
    private final ITradeOrderLogService orderLogService;
    private final ITradePaymentRecordService paymentRecordService;
    private final ITradeRefundRecordService refundRecordService;

    @Override
    public OrderPreviewVO previewOrder(OrderPreviewDTO request) {
        Long userId = authService.requireCurrentUserId();
        TradeSnapshot snapshot = snapshotService.buildTradeSnapshot(userId, request.getAppointmentId());
        CouponCalculationDTO couponCalculation = null;
        if (request.getCouponId() != null) {
            couponCalculation = couponService.calculateSelectedCoupon(
                    userId,
                    snapshot.appointment().getMerchantId(),
                    request.getCouponId(),
                    snapshot.service().getPrice()
            );
        }
        return orderViewService.toPreviewVO(snapshot, couponCalculation);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderCreateVO createOrder(OrderCreateDTO request) {
        Long userId = authService.requireCurrentUserId();
        String lockKey = CREATE_LOCK_PREFIX + userId + ":" + request.getAppointmentId();
        String lockValue = IdUtil.fastSimpleUUID();
        Boolean locked = stringRedisTemplate.opsForValue().setIfAbsent(lockKey, lockValue, Duration.ofSeconds(CREATE_LOCK_SECONDS));
        if (!Boolean.TRUE.equals(locked)) {
            throw TradeErrorCode.IDEMPOTENT_LOCK_FAILED.toException();
        }

        try {
            TradeOrder existingOrder = findOrderByAppointment(request.getAppointmentId());
            if (existingOrder != null) {
                return orderViewService.toCreateVO(existingOrder);
            }

            TradeSnapshot snapshot = snapshotService.buildTradeSnapshot(userId, request.getAppointmentId());
            BigDecimal totalAmount = snapshot.service().getPrice();
            BigDecimal discountAmount = BigDecimal.ZERO;
            BigDecimal payableAmount = totalAmount;
            String orderNo = tradeNoGenerator.generateOrderNo();
            boolean couponLocked = false;

            if (request.getCouponId() != null) {
                CouponCalculationDTO couponCalculation = couponService.calculateSelectedCoupon(
                        userId,
                        snapshot.appointment().getMerchantId(),
                        request.getCouponId(),
                        totalAmount
                );
                discountAmount = couponCalculation.getDiscountAmount();
                payableAmount = couponCalculation.getActualPayAmount();
                couponService.lockCoupon(request.getCouponId(), orderNo);
                couponLocked = true;
            }

            LocalDateTime now = LocalDateTime.now();
            try {
                TradeOrder order = buildPendingOrder(request, snapshot, userId, orderNo, totalAmount, discountAmount, payableAmount, now);
                if (!save(order)) {
                    throw TradeErrorCode.SAVE_FAILED.toException();
                }
                orderItemService.saveSnapshotItem(order.getId(), snapshot, now);
                orderLogService.record(order, userId, OperatorType.USER, OrderAction.CREATE,
                        null, order.getStatus(), "用户创建订单");
                return orderViewService.toCreateVO(order);
            } catch (RuntimeException exception) {
                if (couponLocked) {
                    couponService.safeRollbackCoupon(orderNo, "订单创建失败，释放优惠券");
                }
                throw exception;
            }
        } finally {
            releaseLock(lockKey, lockValue);
        }
    }

    @Override
    public PageResult<OrderListItemVO> queryMyOrders(OrderQueryDTO request) {
        Long userId = authService.requireCurrentUserId();
        Page<TradeOrder> page = lambdaQuery()
                .eq(TradeOrder::getUserId, userId)
                .eq(TradeOrder::getDeleted, NOT_DELETED)
                .eq(StringUtils.hasText(request.getStatus()), TradeOrder::getStatus, request.getStatus())
                .orderByDesc(TradeOrder::getCreatedAt)
                .page(new Page<>(normalizePage(request.getPageNum()), normalizePageSize(request.getPageSize())));
        return PageResult.of(
                page,
                page.getRecords().stream()
                        .map(orderViewService::toListItemVO)
                        .collect(Collectors.toList())
        );
    }

    @Override
    public OrderDetailVO getOrderDetail(Long orderId) {
        Long userId = authService.requireCurrentUserId();
        TradeOrder order = requireOrder(orderId);
        if (!Objects.equals(order.getUserId(), userId)) {
            throw TradeErrorCode.ORDER_FORBIDDEN.toException();
        }
        return orderViewService.toDetailVO(order, orderItemService.requireByOrderId(orderId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PayVO payOrder(Long orderId, OrderPayDTO request) {
        Long userId = authService.requireCurrentUserId();
        TradeOrder order = requireOrder(orderId);
        if (!Objects.equals(order.getUserId(), userId)) {
            throw TradeErrorCode.ORDER_FORBIDDEN.toException();
        }

        OrderStatus orderStatus = parseOrderStatus(order.getStatus());
        if (!orderStatus.canPay()) {
            throw TradeErrorCode.ORDER_STATUS_CONFLICT.toException();
        }

        PayChannel payChannel = parsePayChannel(request.getPayChannel());
        if (payChannel != PayChannel.MOCK) {
            throw TradeErrorCode.PAY_CHANNEL_UNSUPPORTED.toException();
        }

        TradePaymentRecord existingPayment = paymentRecordService.findLatestActiveByOrderId(orderId);
        if (existingPayment != null) {
            return orderViewService.toPayVO(existingPayment);
        }

        TradePaymentRecord payment = paymentRecordService.createPaymentRecord(
                order,
                payChannel,
                tradeNoGenerator.generatePayNo(),
                LocalDateTime.now()
        );
        return orderViewService.toPayVO(payment);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long orderId, OrderCancelDTO request) {
        Long userId = authService.requireCurrentUserId();
        TradeOrder order = requireOrder(orderId);
        if (!Objects.equals(order.getUserId(), userId)) {
            throw TradeErrorCode.ORDER_FORBIDDEN.toException();
        }
        cancelOrderInternal(order, userId, OperatorType.USER, request == null ? null : request.getReason());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundVO applyRefund(Long orderId, OrderRefundDTO request) {
        Long userId = authService.requireCurrentUserId();
        TradeOrder order = requireOrder(orderId);
        if (!Objects.equals(order.getUserId(), userId)) {
            throw TradeErrorCode.ORDER_FORBIDDEN.toException();
        }

        OrderStatus orderStatus = parseOrderStatus(order.getStatus());
        if (!orderStatus.canRefund()) {
            throw TradeErrorCode.ORDER_STATUS_CONFLICT.toException();
        }
        if (refundRecordService.findLatestProcessingByOrderId(orderId) != null) {
            throw TradeErrorCode.REFUND_STATUS_CONFLICT.toException();
        }

        LocalDateTime now = LocalDateTime.now();
        String beforeStatus = order.getStatus();
        TradeRefundRecord refund = refundRecordService.createProcessingRefund(
                order,
                trimToNull(request.getReason()),
                OperatorType.USER,
                tradeNoGenerator.generateRefundNo(),
                now
        );

        order.setStatus(OrderStatus.REFUNDING.getCode())
                .setUpdatedAt(now);
        if (!updateById(order)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
        orderLogService.record(order, userId, OperatorType.USER, OrderAction.REFUND,
                beforeStatus, OrderStatus.REFUNDING.getCode(), trimToNull(request.getReason()));
        return orderViewService.toRefundVO(refund);
    }

    @Override
    public PageResult<MerchantOrderListItemVO> queryMerchantOrders(MerchantOrderQueryDTO request) {
        Long merchantId = authService.requireCurrentMerchantId();
        List<Long> orderIds = Collections.emptyList();
        if (request.getAppointmentDate() != null) {
            orderIds = orderItemService.lambdaQuery()
                    .eq(TradeOrderItem::getAppointmentDate, request.getAppointmentDate())
                    .select(TradeOrderItem::getOrderId)
                    .list()
                    .stream()
                    .map(TradeOrderItem::getOrderId)
                    .distinct()
                    .collect(Collectors.toList());
            if (orderIds.isEmpty()) {
                return PageResult.empty(normalizePage(request.getPageNum()), normalizePageSize(request.getPageSize()));
            }
        }

        Page<TradeOrder> page = lambdaQuery()
                .eq(TradeOrder::getMerchantId, merchantId)
                .eq(TradeOrder::getDeleted, NOT_DELETED)
                .eq(StringUtils.hasText(request.getStatus()), TradeOrder::getStatus, request.getStatus())
                .like(StringUtils.hasText(request.getOrderNo()), TradeOrder::getOrderNo, request.getOrderNo())
                .in(request.getAppointmentDate() != null, TradeOrder::getId, orderIds)
                .orderByDesc(TradeOrder::getCreatedAt)
                .page(new Page<>(normalizePage(request.getPageNum()), normalizePageSize(request.getPageSize())));

        Map<Long, TradeOrderItem> orderItemMap = batchLoadOrderItems(page.getRecords());
        return PageResult.of(
                page,
                page.getRecords().stream()
                        .map(order -> orderViewService.toMerchantListItemVO(order, orderItemMap.get(order.getId())))
                        .collect(Collectors.toList())
        );
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmOrder(Long orderId, OrderConfirmDTO request) {
        merchantTransition(orderId, OrderAction.CONFIRM, OrderStatus.CONFIRMED, request == null ? null : request.getRemark());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void serveOrder(Long orderId, OrderServeDTO request) {
        merchantTransition(orderId, OrderAction.SERVE, OrderStatus.SERVING, request == null ? null : request.getRemark());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeOrder(Long orderId, OrderCompleteDTO request) {
        merchantTransition(orderId, OrderAction.COMPLETE, OrderStatus.COMPLETED, request == null ? null : request.getRemark());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handlePaymentCallback(String channel, PaymentCallbackDTO request) {
        PayChannel payChannel = parsePayChannel(channel);
        if (payChannel != PayChannel.MOCK) {
            throw TradeErrorCode.PAY_CHANNEL_UNSUPPORTED.toException();
        }

        TradePaymentRecord payment = paymentRecordService.requireByPayNo(request.getPayNo());
        if ("SUCCESS".equals(payment.getPayStatus())) {
            return;
        }

        TradeOrder order = requireOrder(payment.getOrderId());
        LocalDateTime now = LocalDateTime.now();
        if (Boolean.FALSE.equals(request.getSuccess())) {
            paymentRecordService.markCallbackFailed(
                    payment,
                    trimToNull(request.getThirdPartyTradeNo()),
                    trimToNull(request.getNotifyContent()),
                    trimToNull(request.getFailReason()),
                    now
            );
            return;
        }

        String beforeStatus = order.getStatus();
        paymentRecordService.markCallbackSuccess(
                payment,
                trimToNull(request.getThirdPartyTradeNo()),
                trimToNull(request.getNotifyContent()),
                now
        );

        if (OrderStatus.PENDING_PAYMENT.getCode().equals(order.getStatus())) {
            order.setStatus(OrderStatus.PAID.getCode())
                    .setPaidAmount(payment.getPayAmount())
                    .setUpdatedAt(now);
            if (!updateById(order)) {
                throw TradeErrorCode.SAVE_FAILED.toException();
            }
            if (order.getCouponId() != null) {
                couponService.consumeCoupon(order.getCouponId(), order.getOrderNo());
            }
            orderLogService.record(order, order.getUserId(), OperatorType.USER, OrderAction.PAY,
                    beforeStatus, OrderStatus.PAID.getCode(), "MOCK支付回调成功");
        }
    }

    @Override
    public PageResult<OrderDetailVO> queryAdminOrders(AdminOrderQueryDTO request) {
        authService.requireCurrentAdmin();
        Page<TradeOrder> page = lambdaQuery()
                .eq(TradeOrder::getDeleted, NOT_DELETED)
                .eq(request.getUserId() != null, TradeOrder::getUserId, request.getUserId())
                .eq(request.getMerchantId() != null, TradeOrder::getMerchantId, request.getMerchantId())
                .eq(StringUtils.hasText(request.getStatus()), TradeOrder::getStatus, request.getStatus())
                .like(StringUtils.hasText(request.getOrderNo()), TradeOrder::getOrderNo, request.getOrderNo())
                .orderByDesc(TradeOrder::getCreatedAt)
                .page(new Page<>(normalizePage(request.getPageNum()), normalizePageSize(request.getPageSize())));

        Map<Long, TradeOrderItem> orderItemMap = batchLoadOrderItems(page.getRecords());
        return PageResult.of(
                page,
                page.getRecords().stream()
                        .map(order -> orderViewService.toDetailVO(order, orderItemMap.get(order.getId())))
                        .collect(Collectors.toList())
        );
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelByAdmin(Long orderId, OrderCancelDTO request) {
        UserCurrentInfoDTO admin = authService.requireCurrentAdmin();
        TradeOrder order = requireOrder(orderId);
        OrderStatus status = parseOrderStatus(order.getStatus());
        if (!status.canAdminCancel()) {
            throw TradeErrorCode.ORDER_STATUS_CONFLICT.toException();
        }
        cancelOrderInternal(order, admin.getId(), OperatorType.ADMIN, request == null ? null : request.getReason());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundVO approveRefund(Long orderId, AdminRefundApproveDTO request) {
        UserCurrentInfoDTO admin = authService.requireCurrentAdmin();
        TradeOrder order = requireOrder(orderId);
        if (!OrderStatus.REFUNDING.getCode().equals(order.getStatus())) {
            throw TradeErrorCode.ORDER_STATUS_CONFLICT.toException();
        }

        TradeRefundRecord refund = refundRecordService.findLatestProcessingByOrderId(orderId);
        if (refund == null) {
            throw TradeErrorCode.REFUND_NOT_FOUND.toException();
        }

        LocalDateTime now = LocalDateTime.now();
        String beforeStatus = order.getStatus();
        refundRecordService.approveRefund(refund, now);
        paymentRecordService.markRefundedSuccessRecords(orderId, now);

        order.setStatus(OrderStatus.REFUNDED.getCode())
                .setUpdatedAt(now);
        if (!updateById(order)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
        orderLogService.record(order, admin.getId(), OperatorType.ADMIN, OrderAction.REFUND_APPROVE,
                beforeStatus, OrderStatus.REFUNDED.getCode(), trimToNull(request == null ? null : request.getRemark()));
        return orderViewService.toRefundVO(refund);
    }

    @Override
    public InternalTradeOrderVO getInternalOrderDetail(Long orderId) {
        TradeOrder order = requireOrder(orderId);
        return orderViewService.toInternalTradeOrderVO(order, orderItemService.requireByOrderId(orderId));
    }

    private TradeOrder buildPendingOrder(OrderCreateDTO request, TradeSnapshot snapshot, Long userId, String orderNo,
                                         BigDecimal totalAmount, BigDecimal discountAmount, BigDecimal payableAmount,
                                         LocalDateTime now) {
        return new TradeOrder()
                .setOrderNo(orderNo)
                .setUserId(userId)
                .setMerchantId(snapshot.appointment().getMerchantId())
                .setAppointmentId(snapshot.appointment().getAppointmentId())
                .setTotalAmount(totalAmount)
                .setDiscountAmount(discountAmount)
                .setPayableAmount(payableAmount)
                .setPaidAmount(BigDecimal.ZERO)
                .setStatus(OrderStatus.PENDING_PAYMENT.getCode())
                .setCouponId(request.getCouponId())
                .setPayDeadline(now.plusMinutes(15))
                .setUserRemark(trimToNull(request.getUserRemark()))
                .setDeleted(NOT_DELETED)
                .setCreatedAt(now)
                .setUpdatedAt(now);
    }

    private void merchantTransition(Long orderId, OrderAction action, OrderStatus targetStatus, String remark) {
        Long merchantId = authService.requireCurrentMerchantId();
        TradeOrder order = requireOrder(orderId);
        if (!Objects.equals(order.getMerchantId(), merchantId)) {
            throw TradeErrorCode.ORDER_FORBIDDEN.toException();
        }

        OrderStatus currentStatus = parseOrderStatus(order.getStatus());
        if ((targetStatus == OrderStatus.CONFIRMED && !currentStatus.canMerchantConfirm())
                || (targetStatus == OrderStatus.SERVING && !currentStatus.canServe())
                || (targetStatus == OrderStatus.COMPLETED && !currentStatus.canComplete())) {
            throw TradeErrorCode.ORDER_STATUS_CONFLICT.toException();
        }

        String beforeStatus = order.getStatus();
        LocalDateTime now = LocalDateTime.now();
        order.setStatus(targetStatus.getCode())
                .setUpdatedAt(now);
        if (targetStatus == OrderStatus.COMPLETED) {
            order.setCompletedTime(now);
        }
        if (!updateById(order)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
        orderLogService.record(order, merchantId, OperatorType.MERCHANT, action,
                beforeStatus, targetStatus.getCode(), trimToNull(remark));
    }

    private void cancelOrderInternal(TradeOrder order, Long operatorId, OperatorType operatorType, String reason) {
        OrderStatus status = parseOrderStatus(order.getStatus());
        if (operatorType == OperatorType.USER && !status.canUserCancel()) {
            throw TradeErrorCode.ORDER_STATUS_CONFLICT.toException();
        }

        String beforeStatus = order.getStatus();
        LocalDateTime now = LocalDateTime.now();
        String trimmedReason = trimToNull(reason);
        order.setStatus(OrderStatus.CANCELLED.getCode())
                .setCancelledBy(operatorType.name())
                .setCancelledReason(trimmedReason)
                .setClosedTime(now)
                .setUpdatedAt(now);
        if (!updateById(order)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
        if (order.getCouponId() != null && OrderStatus.PENDING_PAYMENT.getCode().equals(beforeStatus)) {
            couponService.rollbackCoupon(order.getOrderNo(), trimmedReason);
        }
        orderLogService.record(order, operatorId, operatorType, OrderAction.CANCEL,
                beforeStatus, OrderStatus.CANCELLED.getCode(), trimmedReason);
    }

    private TradeOrder requireOrder(Long orderId) {
        TradeOrder order = lambdaQuery()
                .eq(TradeOrder::getId, orderId)
                .eq(TradeOrder::getDeleted, NOT_DELETED)
                .one();
        if (order == null) {
            throw TradeErrorCode.ORDER_NOT_FOUND.toException();
        }
        return order;
    }

    private TradeOrder findOrderByAppointment(Long appointmentId) {
        return lambdaQuery()
                .eq(TradeOrder::getAppointmentId, appointmentId)
                .eq(TradeOrder::getDeleted, NOT_DELETED)
                .one();
    }

    private Map<Long, TradeOrderItem> batchLoadOrderItems(List<TradeOrder> orders) {
        if (orders == null || orders.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> orderIds = orders.stream().map(TradeOrder::getId).toList();
        return orderItemService.listByOrderIds(orderIds).stream()
                .collect(Collectors.toMap(TradeOrderItem::getOrderId, Function.identity(), (left, right) -> left));
    }

    private OrderStatus parseOrderStatus(String status) {
        try {
            return OrderStatus.of(status);
        } catch (IllegalArgumentException exception) {
            throw TradeErrorCode.ORDER_STATUS_CONFLICT.toException();
        }
    }

    private PayChannel parsePayChannel(String channel) {
        try {
            return PayChannel.of(channel);
        } catch (IllegalArgumentException exception) {
            throw TradeErrorCode.PAY_CHANNEL_UNSUPPORTED.toException();
        }
    }

    private void releaseLock(String lockKey, String lockValue) {
        String currentValue = stringRedisTemplate.opsForValue().get(lockKey);
        if (lockValue.equals(currentValue)) {
            stringRedisTemplate.delete(lockKey);
        }
    }

    private long normalizePage(Integer pageNum) {
        return pageNum == null || pageNum < 1 ? 1L : pageNum.longValue();
    }

    private long normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return 10L;
        }
        return Math.min(pageSize, 100);
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
