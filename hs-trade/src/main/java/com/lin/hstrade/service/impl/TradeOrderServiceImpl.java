package com.lin.hstrade.service.impl;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.hstrade.client.AppointmentClient;
import com.lin.hstrade.client.CatalogClient;
import com.lin.hstrade.client.CouponClient;
import com.lin.hstrade.client.dto.AppointmentDTO;
import com.lin.hstrade.client.dto.CatalogServiceDTO;
import com.lin.hstrade.client.dto.CouponCalculationDTO;
import com.lin.hstrade.client.dto.CouponLockDTO;
import com.lin.hstrade.client.dto.CouponRollbackDTO;
import com.lin.hstrade.client.dto.CouponSelectedCalculateDTO;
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
import com.lin.hstrade.domain.po.TradeOrderLog;
import com.lin.hstrade.domain.po.TradePaymentRecord;
import com.lin.hstrade.domain.po.TradeRefundRecord;
import com.lin.hstrade.domain.vo.MerchantOrderListItemVO;
import com.lin.hstrade.domain.vo.InternalTradeOrderVO;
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
import com.lin.hstrade.enums.PaymentStatus;
import com.lin.hstrade.enums.RefundStatus;
import com.lin.hstrade.exception.TradeErrorCode;
import com.lin.hstrade.mapper.TradeOrderMapper;
import com.lin.hstrade.response.ApiResponse;
import com.lin.hstrade.response.PageResult;
import com.lin.hstrade.service.ITradeOrderItemService;
import com.lin.hstrade.service.ITradeOrderLogService;
import com.lin.hstrade.service.ITradeOrderService;
import com.lin.hstrade.service.ITradePaymentRecordService;
import com.lin.hstrade.service.ITradeRefundRecordService;
import com.lin.hstrade.service.TradeAuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 交易订单服务实现类
 * 负责订单全生命周期管理：试算预览、创建下单、支付回调、状态流转、退款审核及多端查询
 * 支持用户端、商家端、管理员端三种角色的差异化操作权限
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TradeOrderServiceImpl extends ServiceImpl<TradeOrderMapper, TradeOrder> implements ITradeOrderService {

    /** 预约已确认状态标识 */
    private static final String APPOINTMENT_CONFIRMED = "CONFIRMED";
    /** 服务审核通过状态标识 */
    private static final String AUDIT_APPROVED = "APPROVED";
    /** 服务已发布状态标识 */
    private static final String PUBLISH_PUBLISHED = "PUBLISHED";
    /** 订单创建防重锁前缀 */
    private static final String CREATE_LOCK_PREFIX = "trade:create:";
    /** 防重锁超时时间（秒），防止用户狂点提交按钮导致重复下单 */
    private static final long CREATE_LOCK_SECONDS = 10L;
    /** 逻辑删除标识（未删除） */
    private static final Integer NOT_DELETED = 0;

    private final TradeAuthService authService;
    private final AppointmentClient appointmentClient;
    private final CatalogClient catalogClient;
    private final CouponClient couponClient;
    private final StringRedisTemplate stringRedisTemplate;
    private final ITradeOrderItemService orderItemService;
    private final ITradeOrderLogService orderLogService;
    private final ITradePaymentRecordService paymentRecordService;
    private final ITradeRefundRecordService refundRecordService;

    /**
     * 订单试算预览
     * 用户下单前调用，计算服务原价、优惠券抵扣金额及预估实付金额，不产生实际订单
     */
    @Override
    public OrderPreviewVO previewOrder(OrderPreviewDTO request) {
        Long userId = authService.requireCurrentUserId();
        TradeSnapshot snapshot = buildTradeSnapshot(userId, request.getAppointmentId());
        CouponCalculationDTO couponCalculation = null;
        if (request.getCouponId() != null) {
            couponCalculation = calculateSelectedCoupon(userId, snapshot.appointment().getMerchantId(),
                    request.getCouponId(), snapshot.service().getPrice());
        }
        return buildPreviewVO(snapshot, couponCalculation);
    }

    /**
     * 创建订单（核心交易链路）
     * 使用 Redis 分布式锁防重，包含优惠券锁定、订单快照保存、异常回滚等完整流程
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderCreateVO createOrder(OrderCreateDTO request) {
        Long userId = authService.requireCurrentUserId();
        // 基于用户ID+预约ID构建防重锁，防止并发重复提交
        String lockKey = CREATE_LOCK_PREFIX + userId + ":" + request.getAppointmentId();
        String lockValue = IdUtil.fastSimpleUUID();
        Boolean locked = stringRedisTemplate.opsForValue().setIfAbsent(lockKey, lockValue, Duration.ofSeconds(CREATE_LOCK_SECONDS));
        if (!Boolean.TRUE.equals(locked)) {
            throw TradeErrorCode.IDEMPOTENT_LOCK_FAILED.toException();
        }

        try {
            // 幂等校验：若已存在该预约的订单，直接返回（应对网络超时重试场景）
            TradeOrder existingOrder = findOrderByAppointment(request.getAppointmentId());
            if (existingOrder != null) {
                return toCreateVO(existingOrder);
            }

            TradeSnapshot snapshot = buildTradeSnapshot(userId, request.getAppointmentId());
            BigDecimal totalAmount = snapshot.service().getPrice();
            BigDecimal discountAmount = BigDecimal.ZERO;
            BigDecimal payableAmount = totalAmount.subtract(discountAmount);
            String orderNo = buildOrderNo();
            boolean couponLocked = false;

            // 优惠券处理：试算、锁定、记录抵扣金额
            if (request.getCouponId() != null) {
                CouponCalculationDTO couponCalculation = calculateSelectedCoupon(userId,
                        snapshot.appointment().getMerchantId(), request.getCouponId(), totalAmount);
                discountAmount = couponCalculation.getDiscountAmount();
                payableAmount = couponCalculation.getActualPayAmount();
                lockCoupon(request.getCouponId(), orderNo);
                couponLocked = true;
            }
            LocalDateTime now = LocalDateTime.now();

            try {
                TradeOrder order = new TradeOrder()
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
                        .setPayDeadline(now.plusMinutes(15)) // 15分钟支付超时
                        .setUserRemark(trimToNull(request.getUserRemark()))
                        .setDeleted(NOT_DELETED)
                        .setCreatedAt(now)
                        .setUpdatedAt(now);
                if (!save(order)) {
                    throw TradeErrorCode.SAVE_FAILED.toException();
                }

                // 保存订单项快照：固化服务价格、预约时间，防止后续商家改价影响历史订单
                TradeOrderItem item = buildOrderItem(order.getId(), snapshot, now);
                if (!orderItemService.save(item)) {
                    throw TradeErrorCode.SAVE_FAILED.toException();
                }
                saveLog(order, userId, OperatorType.USER, OrderAction.CREATE, null, order.getStatus(), "用户创建订单");
                return toCreateVO(order);
            } catch (RuntimeException exception) {
                // 创建失败时安全回滚已锁定的优惠券
                if (couponLocked) {
                    safeRollbackCoupon(orderNo, "订单创建失败，释放优惠券");
                }
                throw exception;
            }
        } finally {
            // 确保锁一定被释放
            releaseLock(lockKey, lockValue);
        }
    }

    /**
     * 用户端分页查询我的订单列表
     */
    @Override
    public PageResult<OrderListItemVO> queryMyOrders(OrderQueryDTO request) {
        Long userId = authService.requireCurrentUserId();
        Page<TradeOrder> page = lambdaQuery()
                .eq(TradeOrder::getUserId, userId)
                .eq(TradeOrder::getDeleted, NOT_DELETED)
                .eq(StringUtils.hasText(request.getStatus()), TradeOrder::getStatus, request.getStatus())
                .orderByDesc(TradeOrder::getCreatedAt)
                .page(new Page<>(normalizePage(request.getPageNum()), normalizePageSize(request.getPageSize())));
        return PageResult.of(page, page.getRecords().stream().map(this::toListItemVO).collect(Collectors.toList()));
    }

    /**
     * 用户端查询订单详情（含服务快照、金额明细、物流时间等）
     */
    @Override
    public OrderDetailVO getOrderDetail(Long orderId) {
        Long userId = authService.requireCurrentUserId();
        TradeOrder order = requireOrder(orderId);
        if (!Objects.equals(order.getUserId(), userId)) {
            throw TradeErrorCode.ORDER_FORBIDDEN.toException();
        }
        return toDetailVO(order);
    }

    /**
     * 用户发起支付（生成支付流水单，当前仅支持 MOCK 模拟支付）
     */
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

        // 防重：若存在进行中或未支付的流水，直接返回避免重复扣款
        TradePaymentRecord existingPaying = paymentRecordService.lambdaQuery()
                .eq(TradePaymentRecord::getOrderId, orderId)
                .in(TradePaymentRecord::getPayStatus, List.of(PaymentStatus.UNPAID.name(), PaymentStatus.PAYING.name()))
                .orderByDesc(TradePaymentRecord::getCreatedAt)
                .last("limit 1")
                .one();
        if (existingPaying != null) {
            return toPayVO(existingPaying);
        }

        LocalDateTime now = LocalDateTime.now();
        TradePaymentRecord payment = new TradePaymentRecord()
                .setOrderId(order.getId())
                .setOrderNo(order.getOrderNo())
                .setPayNo(buildPayNo())
                .setPayChannel(payChannel.name())
                .setPayStatus(PaymentStatus.PAYING.name())
                .setPayAmount(order.getPayableAmount())
                .setCreatedAt(now)
                .setUpdatedAt(now);
        if (!paymentRecordService.save(payment)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
        return toPayVO(payment);
    }

    /**
     * 用户取消订单（未支付状态可取消，已支付需走退款流程）
     */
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

    /**
     * 用户申请退款（已支付订单可发起，需管理员审核）
     */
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
        // 防重：拦截处理中的退款申请
        TradeRefundRecord processingRefund = refundRecordService.lambdaQuery()
                .eq(TradeRefundRecord::getOrderId, orderId)
                .eq(TradeRefundRecord::getRefundStatus, RefundStatus.PROCESSING.name())
                .one();
        if (processingRefund != null) {
            throw TradeErrorCode.REFUND_STATUS_CONFLICT.toException();
        }

        LocalDateTime now = LocalDateTime.now();
        String beforeStatus = order.getStatus();
        TradeRefundRecord refund = new TradeRefundRecord()
                .setOrderId(order.getId())
                .setOrderNo(order.getOrderNo())
                .setRefundNo(buildRefundNo())
                .setRefundAmount(order.getPaidAmount())
                .setRefundStatus(RefundStatus.PROCESSING.name())
                .setRefundReason(trimToNull(request.getReason()))
                .setApplyBy(OperatorType.USER.name())
                .setCreatedAt(now)
                .setUpdatedAt(now);
        if (!refundRecordService.save(refund)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }

        order.setStatus(OrderStatus.REFUNDING.getCode())
                .setUpdatedAt(now);
        if (!updateById(order)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
        saveLog(order, userId, OperatorType.USER, OrderAction.REFUND,
                beforeStatus, OrderStatus.REFUNDING.getCode(), trimToNull(request.getReason()));
        return toRefundVO(refund);
    }

    /**
     * 商家端分页查询订单列表（支持按预约日期、状态、订单号过滤）
     */
    @Override
    public PageResult<MerchantOrderListItemVO> queryMerchantOrders(MerchantOrderQueryDTO request) {
        Long merchantId = authService.requireCurrentMerchantId();
        List<Long> orderIds = Collections.emptyList();
        // 若指定预约日期，需先从订单项表反查订单ID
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
        List<MerchantOrderListItemVO> items = page.getRecords().stream().map(this::toMerchantListItemVO).collect(Collectors.toList());
        return PageResult.of(page, items);
    }

    /**
     * 商家确认订单（接单，状态流转：已支付 → 已确认）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmOrder(Long orderId, OrderConfirmDTO request) {
        merchantTransition(orderId, OrderAction.CONFIRM, OrderStatus.CONFIRMED, request == null ? null : request.getRemark());
    }

    /**
     * 商家开始服务（状态流转：已确认 → 服务中）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void serveOrder(Long orderId, OrderServeDTO request) {
        merchantTransition(orderId, OrderAction.SERVE, OrderStatus.SERVING, request == null ? null : request.getRemark());
    }

    /**
     * 商家完成服务（状态流转：服务中 → 已完成，触发评价权限）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeOrder(Long orderId, OrderCompleteDTO request) {
        merchantTransition(orderId, OrderAction.COMPLETE, OrderStatus.COMPLETED, request == null ? null : request.getRemark());
    }

    /**
     * 支付渠道回调处理（MOCK 模拟支付成功/失败通知）
     * 需处理支付平台重复回调的幂等问题
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handlePaymentCallback(String channel, PaymentCallbackDTO request) {
        PayChannel payChannel = parsePayChannel(channel);
        if (payChannel != PayChannel.MOCK) {
            throw TradeErrorCode.PAY_CHANNEL_UNSUPPORTED.toException();
        }
        TradePaymentRecord payment = paymentRecordService.lambdaQuery()
                .eq(TradePaymentRecord::getPayNo, request.getPayNo())
                .one();
        if (payment == null) {
            throw TradeErrorCode.PAYMENT_NOT_FOUND.toException();
        }
        if (PaymentStatus.SUCCESS.name().equals(payment.getPayStatus())) {
            // 支付平台可能重复回调，已成功时直接幂等返回
            return;
        }

        TradeOrder order = requireOrder(payment.getOrderId());
        LocalDateTime now = LocalDateTime.now();
        payment.setThirdPartyTradeNo(trimToNull(request.getThirdPartyTradeNo()))
                .setNotifyTime(now)
                .setNotifyContent(trimToNull(request.getNotifyContent()))
                .setUpdatedAt(now);

        if (Boolean.FALSE.equals(request.getSuccess())) {
            payment.setPayStatus(PaymentStatus.FAILED.name())
                    .setFailReason(trimToNull(request.getFailReason()));
            if (!paymentRecordService.updateById(payment)) {
                throw TradeErrorCode.SAVE_FAILED.toException();
            }
            return;
        }

        String beforeStatus = order.getStatus();
        payment.setPayStatus(PaymentStatus.SUCCESS.name())
                .setPayTime(now);
        if (!paymentRecordService.updateById(payment)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }

        if (OrderStatus.PENDING_PAYMENT.getCode().equals(order.getStatus())) {
            order.setStatus(OrderStatus.PAID.getCode())
                    .setPaidAmount(payment.getPayAmount())
                    .setUpdatedAt(now);
            if (!updateById(order)) {
                throw TradeErrorCode.SAVE_FAILED.toException();
            }
            // 支付成功后核销优惠券
            if (order.getCouponId() != null) {
                consumeCoupon(order.getCouponId(), order.getOrderNo());
            }
            saveLog(order, order.getUserId(), OperatorType.USER, OrderAction.PAY,
                    beforeStatus, OrderStatus.PAID.getCode(), "MOCK支付回调成功");
        }
    }

    /**
     * 管理员分页查询全平台订单（支持用户ID、商家ID、状态、订单号组合过滤）
     */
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
        return PageResult.of(page, page.getRecords().stream().map(this::toDetailVO).collect(Collectors.toList()));
    }

    /**
     * 管理员强制取消订单（拦截状态校验，记录操作日志）
     */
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

    /**
     * 管理员审核通过退款申请（状态流转：退款中 → 已退款，更新支付流水状态）
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RefundVO approveRefund(Long orderId, AdminRefundApproveDTO request) {
        UserCurrentInfoDTO admin = authService.requireCurrentAdmin();
        TradeOrder order = requireOrder(orderId);
        if (!OrderStatus.REFUNDING.getCode().equals(order.getStatus())) {
            throw TradeErrorCode.ORDER_STATUS_CONFLICT.toException();
        }
        TradeRefundRecord refund = refundRecordService.lambdaQuery()
                .eq(TradeRefundRecord::getOrderId, orderId)
                .eq(TradeRefundRecord::getRefundStatus, RefundStatus.PROCESSING.name())
                .orderByDesc(TradeRefundRecord::getCreatedAt)
                .last("limit 1")
                .one();
        if (refund == null) {
            throw TradeErrorCode.REFUND_NOT_FOUND.toException();
        }

        LocalDateTime now = LocalDateTime.now();
        String beforeStatus = order.getStatus();
        refund.setRefundStatus(RefundStatus.SUCCESS.name())
                .setThirdPartyRefundNo("MOCK_REFUND_" + refund.getRefundNo())
                .setRefundTime(now)
                .setUpdatedAt(now);
        if (!refundRecordService.updateById(refund)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }

        // 标记原支付流水为已退款
        paymentRecordService.lambdaUpdate()
                .eq(TradePaymentRecord::getOrderId, orderId)
                .eq(TradePaymentRecord::getPayStatus, PaymentStatus.SUCCESS.name())
                .set(TradePaymentRecord::getPayStatus, PaymentStatus.REFUNDED.name())
                .set(TradePaymentRecord::getUpdatedAt, now)
                .update();

        order.setStatus(OrderStatus.REFUNDED.getCode())
                .setUpdatedAt(now);
        if (!updateById(order)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
        saveLog(order, admin.getId(), OperatorType.ADMIN, OrderAction.REFUND_APPROVE,
                beforeStatus, OrderStatus.REFUNDED.getCode(), trimToNull(request == null ? null : request.getRemark()));
        return toRefundVO(refund);
    }

    /**
     * 内部接口：供评价服务（hs-review）查询订单基础信息
     * 仅暴露评价校验所需的最小字段，保护用户隐私
     */
    @Override
    public InternalTradeOrderVO getInternalOrderDetail(Long orderId) {
        TradeOrder order = requireOrder(orderId);
        TradeOrderItem item = findOrderItem(orderId);
        return InternalTradeOrderVO.builder()
                .orderId(order.getId())
                .orderNo(order.getOrderNo())
                .userId(order.getUserId())
                .merchantId(order.getMerchantId())
                .serviceId(item.getServiceId())
                .status(order.getStatus())
                .completedTime(order.getCompletedTime())
                .serviceName(item.getServiceName())
                .coverUrl(item.getCoverUrl())
                .build();
    }

    /**
     * 构建交易快照：校验预约合法性、服务有效性及归属关系
     */
    private TradeSnapshot buildTradeSnapshot(Long userId, Long appointmentId) {
        AppointmentDTO appointment = requireAppointment(appointmentId);
        if (!Objects.equals(appointment.getUserId(), userId)) {
            throw TradeErrorCode.ORDER_FORBIDDEN.toException();
        }
        if (!APPOINTMENT_CONFIRMED.equals(appointment.getStatus())) {
            throw TradeErrorCode.APPOINTMENT_NOT_TRADABLE.toException();
        }
        CatalogServiceDTO service = requireService(appointment.getServiceId());
        if (!Objects.equals(service.getMerchantId(), appointment.getMerchantId())) {
            throw TradeErrorCode.SERVICE_NOT_AVAILABLE.toException();
        }
        if (!AUDIT_APPROVED.equals(service.getAuditStatus()) || !PUBLISH_PUBLISHED.equals(service.getPublishStatus())) {
            throw TradeErrorCode.SERVICE_NOT_AVAILABLE.toException();
        }
        return new TradeSnapshot(appointment, service);
    }

    /** 远程调用预约服务，获取预约详情 */
    private AppointmentDTO requireAppointment(Long appointmentId) {
        ApiResponse<AppointmentDTO> response = appointmentClient.getAppointment(appointmentId);
        if (response == null || response.getData() == null) {
            throw TradeErrorCode.REMOTE_SERVICE_ERROR.toException();
        }
        return response.getData();
    }

    /** 远程调用目录服务，获取服务详情及价格 */
    private CatalogServiceDTO requireService(Long serviceId) {
        ApiResponse<CatalogServiceDTO> response = catalogClient.getServiceDetail(serviceId);
        if (response == null || response.getData() == null) {
            throw TradeErrorCode.REMOTE_SERVICE_ERROR.toException();
        }
        CatalogServiceDTO service = response.getData();
        if (service.getPrice() == null || service.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw TradeErrorCode.SERVICE_NOT_AVAILABLE.toException();
        }
        return service;
    }

    /**
     * 商家侧订单状态流转统一入口
     * 校验商家权限、当前状态是否允许流转，并记录操作日志
     */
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
        order.setStatus(targetStatus.getCode())
                .setUpdatedAt(LocalDateTime.now());
        if (targetStatus == OrderStatus.COMPLETED) {
            order.setCompletedTime(LocalDateTime.now());
        }
        if (!updateById(order)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
        saveLog(order, merchantId, OperatorType.MERCHANT, action, beforeStatus, targetStatus.getCode(), trimToNull(remark));
    }

    /**
     * 订单取消内部实现（用户/管理员共用）
     * 状态流转至已取消，若未支付则释放优惠券，记录关闭时间
     */
    private void cancelOrderInternal(TradeOrder order, Long operatorId, OperatorType operatorType, String reason) {
        OrderStatus status = parseOrderStatus(order.getStatus());
        if (operatorType == OperatorType.USER && !status.canUserCancel()) {
            throw TradeErrorCode.ORDER_STATUS_CONFLICT.toException();
        }
        String beforeStatus = order.getStatus();
        LocalDateTime now = LocalDateTime.now();
        order.setStatus(OrderStatus.CANCELLED.getCode())
                .setCancelledBy(operatorType.name())
                .setCancelledReason(trimToNull(reason))
                .setClosedTime(now)
                .setUpdatedAt(now);
        if (!updateById(order)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
        if (order.getCouponId() != null && OrderStatus.PENDING_PAYMENT.getCode().equals(beforeStatus)) {
            rollbackCoupon(order.getOrderNo(), trimToNull(reason));
        }
        saveLog(order, operatorId, operatorType, OrderAction.CANCEL, beforeStatus, OrderStatus.CANCELLED.getCode(), trimToNull(reason));
    }

    /** 获取订单实体，校验未逻辑删除 */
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

    /** 根据预约ID查询已存在的订单（幂等校验） */
    private TradeOrder findOrderByAppointment(Long appointmentId) {
        return lambdaQuery()
                .eq(TradeOrder::getAppointmentId, appointmentId)
                .eq(TradeOrder::getDeleted, NOT_DELETED)
                .one();
    }

    /** 查询订单项快照 */
    private TradeOrderItem findOrderItem(Long orderId) {
        TradeOrderItem item = orderItemService.lambdaQuery()
                .eq(TradeOrderItem::getOrderId, orderId)
                .one();
        if (item == null) {
            throw TradeErrorCode.ORDER_NOT_FOUND.toException();
        }
        return item;
    }

    /**
     * 构建订单项实体
     * 固化服务价格、时长、预约时间，确保历史订单数据不受后续改价影响
     */
    private TradeOrderItem buildOrderItem(Long orderId, TradeSnapshot snapshot, LocalDateTime now) {
        CatalogServiceDTO service = snapshot.service();
        AppointmentDTO appointment = snapshot.appointment();
        return new TradeOrderItem()
                .setOrderId(orderId)
                .setServiceId(service.getServiceId())
                .setServiceName(service.getServiceName())
                .setCoverUrl(service.getCoverUrl())
                .setCategoryId(service.getCategoryId())
                .setPrice(service.getPrice())
                .setDuration(service.getDuration())
                .setQuantity(1)
                .setSupportHomeService(service.getSupportHomeService())
                .setAppointmentDate(appointment.getAppointmentDate())
                .setStartTime(appointment.getStartTime())
                .setEndTime(appointment.getEndTime())
                .setCreatedAt(now);
    }

    /** 保存订单操作日志（审计追踪） */
    private void saveLog(TradeOrder order, Long operatorId, OperatorType operatorType, OrderAction action,
                         String beforeStatus, String afterStatus, String remark) {
        TradeOrderLog log = new TradeOrderLog()
                .setOrderId(order.getId())
                .setOrderNo(order.getOrderNo())
                .setOperatorId(operatorId)
                .setOperatorType(operatorType.name())
                .setAction(action.name())
                .setBeforeStatus(beforeStatus)
                .setAfterStatus(afterStatus)
                .setRemark(remark)
                .setCreatedAt(LocalDateTime.now());
        orderLogService.save(log);
    }

    /** 构建订单预览响应对象 */
    private OrderPreviewVO buildPreviewVO(TradeSnapshot snapshot, CouponCalculationDTO couponCalculation) {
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

    /** 远程调用优惠券服务：试算指定优惠券的抵扣金额 */
    private CouponCalculationDTO calculateSelectedCoupon(Long userId, Long merchantId, Long userCouponId, BigDecimal totalAmount) {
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

    /** 远程调用优惠券服务：锁定优惠券（下单时冻结） */
    private void lockCoupon(Long userCouponId, String orderNo) {
        Boolean locked = requireCouponResponse(couponClient.lockCoupon(new CouponLockDTO(userCouponId, orderNo)));
        if (!Boolean.TRUE.equals(locked)) {
            throw TradeErrorCode.REMOTE_SERVICE_ERROR.toException();
        }
    }

    /** 远程调用优惠券服务：核销优惠券（支付成功后） */
    private void consumeCoupon(Long userCouponId, String orderNo) {
        Boolean consumed = requireCouponResponse(couponClient.consumeCoupon(new CouponLockDTO(userCouponId, orderNo)));
        if (!Boolean.TRUE.equals(consumed)) {
            throw TradeErrorCode.REMOTE_SERVICE_ERROR.toException();
        }
    }

    /** 远程调用优惠券服务：回退优惠券（取消订单/创建失败时） */
    private void rollbackCoupon(String orderNo, String reason) {
        Boolean rolledBack = requireCouponResponse(couponClient.rollbackCoupon(new CouponRollbackDTO(orderNo, reason)));
        if (!Boolean.TRUE.equals(rolledBack)) {
            throw TradeErrorCode.REMOTE_SERVICE_ERROR.toException();
        }
    }

    /** 安全回滚优惠券：捕获异常并记录日志，避免主流程抛出掩盖原始业务异常 */
    private void safeRollbackCoupon(String orderNo, String reason) {
        try {
            rollbackCoupon(orderNo, reason);
        } catch (Exception exception) {
            log.warn("订单创建失败后回滚优惠券失败，orderNo={}", orderNo, exception);
        }
    }

    /** 解析优惠券服务响应，统一处理远程异常与状态码映射 */
    private <T> T requireCouponResponse(ApiResponse<T> response) {
        if (response == null) {
            throw TradeErrorCode.REMOTE_SERVICE_ERROR.toException();
        }
        if (!Objects.equals(response.getCode(), 200)) {
            throw new com.lin.hstrade.exception.TradeBizException(mapHttpStatus(response.getCode()),
                    response.getCode(), response.getMessage());
        }
        return response.getData();
    }

    /** 将业务错误码映射为 HTTP 状态码 */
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

    /** 转换为下单响应 VO */
    private OrderCreateVO toCreateVO(TradeOrder order) {
        return OrderCreateVO.builder()
                .orderId(order.getId())
                .orderNo(order.getOrderNo())
                .status(order.getStatus())
                .build();
    }

    /** 转换为用户端订单列表 VO */
    private OrderListItemVO toListItemVO(TradeOrder order) {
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

    /** 转换为商家端订单列表 VO（含预约时间快照） */
    private MerchantOrderListItemVO toMerchantListItemVO(TradeOrder order) {
        TradeOrderItem item = findOrderItem(order.getId());
        return MerchantOrderListItemVO.builder()
                .orderId(order.getId())
                .orderNo(order.getOrderNo())
                .userId(order.getUserId())
                .appointmentId(order.getAppointmentId())
                .payableAmount(order.getPayableAmount())
                .paidAmount(order.getPaidAmount())
                .status(order.getStatus())
                .appointmentDate(item.getAppointmentDate())
                .startTime(item.getStartTime())
                .endTime(item.getEndTime())
                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }

    /** 转换为订单详情 VO（含完整金额明细、服务快照、操作记录） */
    private OrderDetailVO toDetailVO(TradeOrder order) {
        TradeOrderItem item = findOrderItem(order.getId());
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
                .serviceId(item.getServiceId())
                .serviceName(item.getServiceName())
                .coverUrl(item.getCoverUrl())
                .categoryId(item.getCategoryId())
                .price(item.getPrice())
                .duration(item.getDuration())
                .quantity(item.getQuantity())
                .supportHomeService(item.getSupportHomeService())
                .appointmentDate(item.getAppointmentDate())
                .startTime(item.getStartTime())
                .endTime(item.getEndTime())
                .build();
    }

    /** 转换为支付响应 VO */
    private PayVO toPayVO(TradePaymentRecord payment) {
        return PayVO.builder()
                .payNo(payment.getPayNo())
                .payAmount(payment.getPayAmount())
                .payChannel(payment.getPayChannel())
                .payStatus(payment.getPayStatus())
                .mockPayUrl("mock://pay/success?payNo=" + payment.getPayNo())
                .build();
    }

    /** 转换为退款响应 VO */
    private RefundVO toRefundVO(TradeRefundRecord refund) {
        return RefundVO.builder()
                .refundNo(refund.getRefundNo())
                .refundAmount(refund.getRefundAmount())
                .refundStatus(refund.getRefundStatus())
                .build();
    }

    /** 解析订单状态枚举，异常时转为业务错误码 */
    private OrderStatus parseOrderStatus(String status) {
        try {
            return OrderStatus.of(status);
        } catch (IllegalArgumentException exception) {
            throw TradeErrorCode.ORDER_STATUS_CONFLICT.toException();
        }
    }

    /** 解析支付渠道枚举 */
    private PayChannel parsePayChannel(String channel) {
        try {
            return PayChannel.of(channel);
        } catch (IllegalArgumentException exception) {
            throw TradeErrorCode.PAY_CHANNEL_UNSUPPORTED.toException();
        }
    }

    /** 生成订单号：ORD + 时间戳(17位) + UUID前8位 */
    private String buildOrderNo() {
        return "ORD" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
                + IdUtil.fastSimpleUUID().substring(0, 8).toUpperCase();
    }

    /** 生成支付流水号：PAY + 时间戳 + UUID前8位 */
    private String buildPayNo() {
        return "PAY" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
                + IdUtil.fastSimpleUUID().substring(0, 8).toUpperCase();
    }

    /** 生成退款单号：RF + 时间戳 + UUID前8位 */
    private String buildRefundNo() {
        return "RF" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS"))
                + IdUtil.fastSimpleUUID().substring(0, 8).toUpperCase();
    }

    /** 释放 Redis 分布式锁（校验 Value 防止误删他人锁） */
    private void releaseLock(String lockKey, String lockValue) {
        String currentValue = stringRedisTemplate.opsForValue().get(lockKey);
        if (lockValue.equals(currentValue)) {
            stringRedisTemplate.delete(lockKey);
        }
    }

    /** 页码默认值保护（最小为 1） */
    private long normalizePage(Integer pageNum) {
        return pageNum == null || pageNum < 1 ? 1L : pageNum.longValue();
    }

    /** 分页大小限制（默认 10，最大 100，防止恶意拉取全量数据） */
    private long normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return 10L;
        }
        return Math.min(pageSize, 100);
    }

    /** 字符串去空处理，空字符串转为 null 避免数据库存储脏数据 */
    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    /** 交易快照记录：封装预约信息与服务信息，确保创建订单时数据一致性 */
    private record TradeSnapshot(AppointmentDTO appointment, CatalogServiceDTO service) {
    }
}
