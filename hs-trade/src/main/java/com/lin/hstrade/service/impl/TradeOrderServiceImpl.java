package com.lin.hstrade.service.impl;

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
import com.lin.hstrade.domain.vo.InternalAppointmentOrderVO;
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
import com.lin.hstrade.service.TradeOrderAsyncService;
import com.lin.hstrade.service.TradeCouponService;
import com.lin.hstrade.service.TradeOrderViewService;
import com.lin.hstrade.service.TradeSnapshot;
import com.lin.hstrade.service.TradeSnapshotService;
import com.lin.hstrade.util.TradeNoGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 交易订单服务实现类，负责订单全生命周期的流程编排。
 * <p>
 * 主要职责包括：
 * <ul>
 *   <li>订单预览：计算订单金额、优惠券折扣等</li>
 *   <li>订单创建：使用Redisson分布式锁保证幂等性，事务提交后释放锁</li>
 *   <li>订单查询：支持用户端、商户端、管理端的分页查询</li>
 *   <li>订单状态流转：支付、取消、退款、确认、服务中、完成等状态变更</li>
 *   <li>支付回调处理：处理第三方支付平台的回调通知</li>
 *   <li>内部管理接口：为其他微服务提供订单数据查询</li>
 * </ul>
 * </p>
 * <p>
 * 并发控制策略：
 * <ul>
 *   <li>订单创建使用Redisson分布式锁，锁粒度为用户ID+预约ID</li>
 *   <li>通过TransactionSynchronizationManager确保事务提交后释放锁，避免脏读</li>
 *   <li>数据库层面建议为appointment_id添加唯一索引作为最终防线</li>
 * </ul>
 * </p>
 *
 * @author lin
 * @since 1.0.0
 */
@Service
@RequiredArgsConstructor
public class TradeOrderServiceImpl extends ServiceImpl<TradeOrderMapper, TradeOrder> implements ITradeOrderService {

    /**
     * 订单创建分布式锁的前缀
     * 完整锁格式：trade:create:{userId}:{appointmentId}
     */
    private static final String CREATE_LOCK_PREFIX = "trade:create:";

    /**
     * 分布式锁的超时时间（秒）
     * 防止业务异常导致锁无法释放
     */
    private static final long CREATE_LOCK_SECONDS = 10L;

    /**
     * 逻辑删除标识：未删除
     */
    private static final Integer NOT_DELETED = 0;

    /**
     * 认证服务，用于获取当前用户信息
     */
    private final TradeAuthService authService;

    /**
     * 交易快照服务，用于构建订单快照数据
     */
    private final TradeSnapshotService snapshotService;

    /**
     * 优惠券服务，用于计算和锁定优惠券
     */
    private final TradeCouponService couponService;

    /**
     * 订单视图服务，用于将PO转换为VO
     */
    private final TradeOrderViewService orderViewService;

    /**
     * 交易单号生成器，用于生成订单号、支付单号、退款单号
     */
    private final TradeNoGenerator tradeNoGenerator;

    /**
     * Redisson客户端，用于实现分布式锁
     */
    private final RedissonClient redissonClient;

    /**
     * 订单项服务，用于保存订单快照明细
     */
    private final ITradeOrderItemService orderItemService;

    /**
     * 订单日志服务，用于记录订单状态变更日志
     */
    private final ITradeOrderLogService orderLogService;

    /**
     * 支付记录服务，用于管理支付流水
     */
    private final ITradePaymentRecordService paymentRecordService;

    /**
     * 退款记录服务，用于管理退款流水
     */
    private final ITradeRefundRecordService refundRecordService;
    private final TradeOrderAsyncService tradeOrderAsyncService;
    private final TransactionTemplate transactionTemplate;
    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 支付超时时间，默认 10 分钟，可通过配置覆盖。
     */
    @Value("${trade.order.pay-timeout-minutes:10}")
    private long payTimeoutMinutes;

    /**
     * 预览订单信息
     * <p>
     * 根据预约ID和可选的优惠券ID，计算订单的总金额、优惠金额和实付金额。
     * 此方法不会创建订单，仅用于前端展示预估价格。
     * </p>
     *
     * @param request 订单预览请求参数，包含预约ID和优惠券ID
     * @return 订单预览视图对象，包含金额明细和服务信息
     */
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

    /**
     * 创建订单
     * <p>
     * 核心业务流程：
     * <ol>
     *   <li>获取Redisson分布式锁，锁粒度为用户ID+预约ID，防止重复下单</li>
     *   <li>检查是否已存在该预约的订单，存在则直接返回（幂等性）</li>
     *   <li>构建交易快照，获取服务和预约信息</li>
     *   <li>计算优惠券折扣，锁定优惠券</li>
     *   <li>创建待支付订单和订单项</li>
     *   <li>记录订单创建日志</li>
     *   <li>注册事务同步回调，在事务提交后释放分布式锁</li>
     * </ol>
     * </p>
     * <p>
     * 并发安全保证：
     * <ul>
     *   <li>使用Redisson可重入锁，支持自动续期（看门狗机制）</li>
     *   <li>通过TransactionSynchronizationManager确保锁在事务提交后释放</li>
     *   <li>异常情况立即释放锁，避免死锁</li>
     * </ul>
     * </p>
     * <p>
     * 异常处理：
     * <ul>
     *   <li>获取锁失败：抛出IDEMPOTENT_LOCK_FAILED异常</li>
     *   <li>订单保存失败：回滚优惠券锁定，抛出SAVE_FAILED异常</li>
     *   <li>其他运行时异常：回滚优惠券锁定，向上抛出</li>
     * </ul>
     * </p>
     *
     * @param request 订单创建请求参数，包含预约ID、优惠券ID、用户备注等
     * @return 订单创建结果，包含订单ID和订单号
     */
    @Override
    public OrderCreateVO createOrder(OrderCreateDTO request) {
        Long userId = authService.requireCurrentUserId();
        TradeSnapshot snapshot = request.getCouponId() == null ? null
                : snapshotService.buildTradeSnapshot(userId, request.getAppointmentId());
        CouponCalculationDTO couponCalculation = prepareCouponCalculation(userId, request, snapshot);
        // 只有秒杀券流量走异步建单，普通下单仍保持同步流程
        if (isSeckillCoupon(couponCalculation)) {
            TradeOrder existingOrder = findOrderByAppointment(request.getAppointmentId());
            if (existingOrder != null) {
                return orderViewService.toCreateVO(existingOrder);
            }
            return tradeOrderAsyncService.acceptCreateRequest(userId, request);
        }
        return createOrderWithLock(userId, request, snapshot, couponCalculation);
    }

    @Override
    public OrderCreateVO getCreateRequestStatus(String requestId) {
        return tradeOrderAsyncService.getRequestStatus(requestId);
    }

    /**
     * 供异步消费者调用的建单入口。
     * 这里会复用同一套锁和事务逻辑，只是跳过“是否走异步”的判断。
     */
    public OrderCreateVO createOrderForAsync(Long userId, OrderCreateDTO request) {
        return createOrderWithLock(userId, request, null, null);
    }

    /**
     * 对外层只暴露“先拿锁，再开启事务”的流程，
     * 避免锁等待把数据库事务和连接一起占住。
     */
    private OrderCreateVO createOrderWithLock(Long userId, OrderCreateDTO request,
                                              TradeSnapshot preparedSnapshot,
                                              CouponCalculationDTO preparedCouponCalculation) {
        String lockKey = CREATE_LOCK_PREFIX + userId + ":" + request.getAppointmentId();
        RLock lock = redissonClient.getLock(lockKey);
        boolean locked = false;
        AtomicBoolean unlockManagedByTransaction = new AtomicBoolean(false);
        try {
            locked = lock.tryLock(CREATE_LOCK_SECONDS, TimeUnit.SECONDS);
            if (!locked) {
                throw TradeErrorCode.IDEMPOTENT_LOCK_FAILED.toException();
            }
            TradeOrder existingOrder = findOrderByAppointment(request.getAppointmentId());
            if (existingOrder != null) {
                return orderViewService.toCreateVO(existingOrder);
            }
            TradeSnapshot snapshot = preparedSnapshot != null
                    ? preparedSnapshot
                    : snapshotService.buildTradeSnapshot(userId, request.getAppointmentId());
            OrderCreateVO result = transactionTemplate.execute(status -> {
                registerUnlockAfterCompletion(lock, unlockManagedByTransaction);
                return createOrderInTransaction(userId, request, snapshot, preparedCouponCalculation);
            });
            if (result == null) {
                throw TradeErrorCode.SAVE_FAILED.toException();
            }
            return result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw TradeErrorCode.IDEMPOTENT_LOCK_FAILED.toException();
        } finally {
            if (locked && !unlockManagedByTransaction.get() && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 真正的建单落库逻辑。
     * 进入这里以后事务已经打开，但锁已经在事务外拿到了。
     */
    private OrderCreateVO createOrderInTransaction(Long userId, OrderCreateDTO request,
                                                   TradeSnapshot snapshot,
                                                   CouponCalculationDTO preparedCouponCalculation) {
        BigDecimal totalAmount = snapshot.service().getPrice();
        BigDecimal discountAmount = BigDecimal.ZERO;
        BigDecimal payableAmount = totalAmount;
        String orderNo = tradeNoGenerator.generateOrderNo();
        boolean couponLocked = false;
        CouponCalculationDTO couponCalculation = preparedCouponCalculation;
        if (request.getCouponId() != null && couponCalculation == null) {
            couponCalculation = couponService.calculateSelectedCoupon(
                    userId,
                    snapshot.appointment().getMerchantId(),
                    request.getCouponId(),
                    totalAmount
            );
        }
        if (request.getCouponId() != null && couponCalculation != null) {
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
            registerDelayedCloseAfterCommit(order);
            return orderViewService.toCreateVO(order);
        } catch (DuplicateKeyException exception) {
            if (couponLocked) {
                couponService.safeRollbackCoupon(orderNo, "预约已存在订单，释放优惠券");
            }
            TradeOrder existingOrder = findOrderByAppointment(request.getAppointmentId());
            if (existingOrder != null) {
                return orderViewService.toCreateVO(existingOrder);
            }
            throw TradeErrorCode.ORDER_ALREADY_EXISTS.toException();
        } catch (RuntimeException exception) {
            if (couponLocked) {
                couponService.safeRollbackCoupon(orderNo, "订单创建失败，释放优惠券");
            }
            throw exception;
        }
    }

    /**
     * 根据已选优惠券补齐计算结果。
     * 普通单和异步单都通过这个结果判断是否需要走秒杀排队。
     */
    private CouponCalculationDTO prepareCouponCalculation(Long userId, OrderCreateDTO request, TradeSnapshot preparedSnapshot) {
        if (request.getCouponId() == null) {
            return null;
        }
        TradeSnapshot snapshot = preparedSnapshot != null
                ? preparedSnapshot
                : snapshotService.buildTradeSnapshot(userId, request.getAppointmentId());
        return couponService.calculateSelectedCoupon(
                userId,
                snapshot.appointment().getMerchantId(),
                request.getCouponId(),
                snapshot.service().getPrice()
        );
    }

    private boolean isSeckillCoupon(CouponCalculationDTO couponCalculation) {
        return couponCalculation != null && "SECKILL".equalsIgnoreCase(couponCalculation.getIssueMode());
    }

    /**
     * 把解锁动作统一放到 afterCompletion，确保提交成功、回滚失败都能释放锁。
     */
    private void registerUnlockAfterCompletion(RLock lock, AtomicBoolean unlockManagedByTransaction) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (lock.isHeldByCurrentThread()) {
                    lock.unlock();
                }
            }
        });
        unlockManagedByTransaction.set(true);
    }

    /**
     * 建单提交成功后再投递延迟关单消息，避免回滚订单也被安排自动关闭。
     */
    private void registerDelayedCloseAfterCommit(TradeOrder order) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                tradeOrderAsyncService.publishDelayedClose(order.getId(), order.getPayDeadline());
            }
        });
    }

    /**
     * 查询我的订单列表
     * <p>
     * 根据用户ID和可选的状态筛选条件，分页查询订单列表。
     * 仅返回未删除的订单，按创建时间倒序排列。
     * </p>
     *
     * @param request 订单查询请求参数，包含页码、每页大小、状态筛选
     * @return 分页订单列表视图对象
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
        return PageResult.of(
                page,
                page.getRecords().stream()
                        .map(orderViewService::toListItemVO)
                        .collect(Collectors.toList())
        );
    }

    /**
     * 获取订单详情
     * <p>
     * 根据订单ID查询订单详细信息，包括订单项。
     * 会校验订单归属权，用户只能查看自己的订单。
     * </p>
     *
     * @param orderId 订单ID
     * @return 订单详情视图对象
     */
    @Override
    public OrderDetailVO getOrderDetail(Long orderId) {
        Long userId = authService.requireCurrentUserId();
        TradeOrder order = requireOrder(orderId);
        if (!Objects.equals(order.getUserId(), userId)) {
            throw TradeErrorCode.ORDER_FORBIDDEN.toException();
        }
        return orderViewService.toDetailVO(order, orderItemService.requireByOrderId(orderId));
    }

    /**
     * 支付订单
     * <p>
     * 创建支付记录，目前仅支持MOCK支付渠道。
     * 如果已存在活跃的支付记录，则直接返回该记录（幂等性）。
     * </p>
     * <p>
     * 前置条件：
     * <ul>
     *   <li>订单状态必须为待支付</li>
     *   <li>用户必须是订单所有者</li>
     * </ul>
     * </p>
     *
     * @param orderId 订单ID
     * @param request 支付请求参数，包含支付渠道
     * @return 支付视图对象，包含支付单号和支付信息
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

    /**
     * 取消订单
     * <p>
     * 用户主动取消订单，会校验订单状态是否允许取消。
     * 如果订单使用了优惠券且处于待支付状态，会回滚优惠券。
     * </p>
     *
     * @param orderId 订单ID
     * @param request 取消请求参数，包含取消原因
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
     * 申请退款
     * <p>
     * 用户发起退款申请，将订单状态变更为退款中。
     * 会检查是否存在进行中的退款，避免重复申请。
     * </p>
     * <p>
     * 前置条件：
     * <ul>
     *   <li>订单状态必须允许退款（已支付或服务中）</li>
     *   <li>不存在进行中的退款记录</li>
     * </ul>
     * </p>
     *
     * @param orderId 订单ID
     * @param request 退款请求参数，包含退款原因
     * @return 退款视图对象，包含退款单号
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

    /**
     * 查询商户订单列表
     * <p>
     * 商户端分页查询订单列表，支持按日期、状态、订单号筛选。
     * 会自动关联订单项以获取预约日期等信息。
     * </p>
     *
     * @param request 商户订单查询请求参数
     * @return 分页商户订单列表视图对象
     */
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

    /**
     * 商户确认订单
     * <p>
     * 商户确认用户订单，将订单状态从已支付变更为已确认。
     * </p>
     *
     * @param orderId 订单ID
     * @param request 确认请求参数，包含备注信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmOrder(Long orderId, OrderConfirmDTO request) {
        merchantTransition(orderId, OrderAction.CONFIRM, OrderStatus.CONFIRMED, request == null ? null : request.getRemark());
    }

    /**
     * 商户开始服务
     * <p>
     * 商户标记订单开始服务，将订单状态变更为服务中。
     * </p>
     *
     * @param orderId 订单ID
     * @param request 服务请求参数，包含备注信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void serveOrder(Long orderId, OrderServeDTO request) {
        merchantTransition(orderId, OrderAction.SERVE, OrderStatus.SERVING, request == null ? null : request.getRemark());
    }

    /**
     * 商户完成订单
     * <p>
     * 商户标记订单服务完成，将订单状态变更为已完成，并记录完成时间。
     * </p>
     *
     * @param orderId 订单ID
     * @param request 完成请求参数，包含备注信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void completeOrder(Long orderId, OrderCompleteDTO request) {
        merchantTransition(orderId, OrderAction.COMPLETE, OrderStatus.COMPLETED, request == null ? null : request.getRemark());
    }

    /**
     * 处理支付回调
     * <p>
     * 处理第三方支付平台的回调通知，目前仅支持MOCK支付渠道。
     * 回调成功时，将订单状态从待支付变更为已支付，并消费优惠券。
     * </p>
     * <p>
     * 幂等性保证：
     * <ul>
     *   <li>如果支付记录已是成功状态，直接返回</li>
     *   <li>只有待支付状态的订单才会更新为已支付</li>
     * </ul>
     * </p>
     *
     * @param channel 支付渠道
     * @param request 支付回调请求参数，包含支付单号、第三方交易号、回调内容等
     */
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

    /**
     * 管理员查询订单列表
     * <p>
     * 管理端分页查询所有订单，支持按用户ID、商户ID、状态、订单号筛选。
     * 需要管理员权限才能访问。
     * </p>
     *
     * @param request 管理员订单查询请求参数
     * @return 分页订单详情视图对象列表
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

        Map<Long, TradeOrderItem> orderItemMap = batchLoadOrderItems(page.getRecords());
        return PageResult.of(
                page,
                page.getRecords().stream()
                        .map(order -> orderViewService.toDetailVO(order, orderItemMap.get(order.getId())))
                        .collect(Collectors.toList())
        );
    }

    /**
     * 管理员取消订单
     * <p>
     * 管理员强制取消订单，会校验订单状态是否允许取消。
     * 如果订单使用了优惠券且处于待支付状态，会回滚优惠券。
     * </p>
     *
     * @param orderId 订单ID
     * @param request 取消请求参数，包含取消原因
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
     * 管理员审批退款
     * <p>
     * 管理员审批用户的退款申请，审批通过后：
     * <ul>
     *   <li>将退款记录标记为已批准</li>
     *   <li>将支付记录标记为已退款</li>
     *   <li>将订单状态变更为已退款</li>
     * </ul>
     * </p>
     *
     * @param orderId 订单ID
     * @param request 退款审批请求参数，包含审批备注
     * @return 退款视图对象
     */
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

    /**
     * 获取内部订单详情
     * <p>
     * 为其他微服务提供订单详情查询接口，返回内部视图对象。
     * 不进行权限校验，仅供内部服务调用。
     * </p>
     *
     * @param orderId 订单ID
     * @return 内部订单视图对象
     */
    @Override
    public InternalTradeOrderVO getInternalOrderDetail(Long orderId) {
        TradeOrder order = requireOrder(orderId);
        return orderViewService.toInternalTradeOrderVO(order, orderItemService.requireByOrderId(orderId));
    }

    /**
     * 批量查询预约关联的订单
     * <p>
     * 根据预约ID列表批量查询对应的订单信息，返回预约ID到订单的映射关系。
     * 用于预约服务查询哪些预约已创建订单。
     * </p>
     * <p>
     * 注意：如果一个预约有多个订单（理论上不应该发生），只返回最新创建的订单。
     * </p>
     *
     * @param appointmentIds 预约ID列表
     * @return 预约ID到内部预约订单视图的映射
     */
    @Override
    public Map<Long, InternalAppointmentOrderVO> queryInternalOrdersByAppointmentIds(List<Long> appointmentIds) {
        List<Long> normalizedIds = normalizeIds(appointmentIds);
        if (normalizedIds.isEmpty()) {
            return Collections.emptyMap();
        }

        return lambdaQuery()
                .in(TradeOrder::getAppointmentId, normalizedIds)
                .eq(TradeOrder::getDeleted, NOT_DELETED)
                .orderByDesc(TradeOrder::getCreatedAt)
                .list()
                .stream()
                .filter(order -> order.getAppointmentId() != null)
                .collect(Collectors.toMap(
                        TradeOrder::getAppointmentId,
                        orderViewService::toInternalAppointmentOrderVO,
                        (left, right) -> left,
                        LinkedHashMap::new
                ));
    }

    /**
     * RabbitMQ 死信回调进入这里自动关单。
     * 只有待支付订单会真正关闭，其他状态直接忽略。
     */
    @Transactional(rollbackFor = Exception.class)
    public void closeExpiredOrder(Long orderId) {
        TradeOrder order = requireOrder(orderId);
        if (!OrderStatus.PENDING_PAYMENT.getCode().equals(order.getStatus())) {
            return;
        }
        closePendingOrderInternal(order, "支付超时，系统自动关闭");
    }

    /**
     * 构建待支付订单对象
     * <p>
     * 根据请求参数和交易快照，初始化订单的基本信息。
     * 订单初始状态为待支付，支付超时时间默认 10 分钟，可配置覆盖。
     * </p>
     *
     * @param request 订单创建请求参数
     * @param snapshot 交易快照，包含服务和预约信息
     * @param userId 用户ID
     * @param orderNo 订单号
     * @param totalAmount 订单总金额
     * @param discountAmount 优惠金额
     * @param payableAmount 实付金额
     * @param now 当前时间
     * @return 待支付的订单对象
     */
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
                .setPayDeadline(now.plusMinutes(payTimeoutMinutes))
                .setUserRemark(trimToNull(request.getUserRemark()))
                .setDeleted(NOT_DELETED)
                .setCreatedAt(now)
                .setUpdatedAt(now);
    }

    /**
     * 商户端订单状态流转
     * <p>
     * 统一处理商户端的订单状态变更，包括确认、服务中、完成等操作。
     * 会校验商户权限和订单状态是否允许流转。
     * </p>
     *
     * @param orderId 订单ID
     * @param action 订单操作类型
     * @param targetStatus 目标状态
     * @param remark 操作备注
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

    /**
     * 内部方法：取消订单
     * <p>
     * 统一的订单取消逻辑，供用户取消和管理员取消共用。
     * 会更新订单状态、取消人、取消原因和关闭时间。
     * 如果订单使用了优惠券且处于待支付状态，会回滚优惠券。
     * </p>
     *
     * @param order 订单对象
     * @param operatorId 操作人ID
     * @param operatorType 操作人类型（用户/管理员）
     * @param reason 取消原因
     */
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

    /**
     * 自动关单与用户取消订单类似，但状态流转和日志动作不同。
     */
    private void closePendingOrderInternal(TradeOrder order, String reason) {
        String beforeStatus = order.getStatus();
        LocalDateTime now = LocalDateTime.now();
        String trimmedReason = trimToNull(reason);
        order.setStatus(OrderStatus.CLOSED.getCode())
                .setCancelledBy(OperatorType.SYSTEM.name())
                .setCancelledReason(trimmedReason)
                .setClosedTime(now)
                .setUpdatedAt(now);
        if (!updateById(order)) {
            throw TradeErrorCode.SAVE_FAILED.toException();
        }
        paymentRecordService.closeActiveRecords(order.getId(), trimmedReason, now);
        if (order.getCouponId() != null) {
            couponService.rollbackCoupon(order.getOrderNo(), trimmedReason);
        }
        orderLogService.record(order, 0L, OperatorType.SYSTEM, OrderAction.CLOSE,
                beforeStatus, OrderStatus.CLOSED.getCode(), trimmedReason);
    }

    /**
     * 获取订单对象，不存在则抛出异常
     * <p>
     * 查询未删除的订单，如果订单不存在或已删除，抛出ORDER_NOT_FOUND异常。
     * </p>
     *
     * @param orderId 订单ID
     * @return 订单对象
     */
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

    /**
     * 根据预约ID查询订单
     * <p>
     * 查询指定预约关联的未删除订单，用于幂等性检查。
     * </p>
     *
     * @param appointmentId 预约ID
     * @return 订单对象，不存在则返回null
     */
    private TradeOrder findOrderByAppointment(Long appointmentId) {
        return lambdaQuery()
                .eq(TradeOrder::getAppointmentId, appointmentId)
                .eq(TradeOrder::getDeleted, NOT_DELETED)
                .one();
    }

    /**
     * 批量加载订单项
     * <p>
     * 根据订单列表批量查询订单项，返回订单ID到订单项的映射。
     * 用于优化N+1查询问题。
     * </p>
     *
     * @param orders 订单列表
     * @return 订单ID到订单项的映射
     */
    private Map<Long, TradeOrderItem> batchLoadOrderItems(List<TradeOrder> orders) {
        if (orders == null || orders.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Long> orderIds = orders.stream().map(TradeOrder::getId).toList();
        return orderItemService.listByOrderIds(orderIds).stream()
                .collect(Collectors.toMap(TradeOrderItem::getOrderId, Function.identity(), (left, right) -> left));
    }

    /**
     * 标准化ID列表
     * <p>
     * 过滤空值、去重，返回干净的ID列表。
     * </p>
     *
     * @param ids 原始ID列表
     * @return 标准化后的ID列表
     */
    private List<Long> normalizeIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        return ids.stream()
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * 解析订单状态枚举
     * <p>
     * 将字符串状态码转换为OrderStatus枚举，转换失败抛出ORDER_STATUS_CONFLICT异常。
     * </p>
     *
     * @param status 状态码字符串
     * @return 订单状态枚举
     */
    private OrderStatus parseOrderStatus(String status) {
        try {
            return OrderStatus.of(status);
        } catch (IllegalArgumentException exception) {
            throw TradeErrorCode.ORDER_STATUS_CONFLICT.toException();
        }
    }

    /**
     * 解析支付渠道枚举
     * <p>
     * 将字符串渠道码转换为PayChannel枚举，转换失败抛出PAY_CHANNEL_UNSUPPORTED异常。
     * </p>
     *
     * @param channel 渠道码字符串
     * @return 支付渠道枚举
     */
    private PayChannel parsePayChannel(String channel) {
        try {
            return PayChannel.of(channel);
        } catch (IllegalArgumentException exception) {
            throw TradeErrorCode.PAY_CHANNEL_UNSUPPORTED.toException();
        }
    }

    /**
     * 释放分布式锁
     * <p>
     * 检查锁的持有者，只有当前线程持有的锁才会被释放。
     * 注意：使用Redisson后，此方法已被替换为lock.unlock()，保留仅供参考。
     * </p>
     *
     * @param lockKey 锁的key
     * @param lockValue 锁的值（用于验证持有者）
     * @deprecated 已迁移至Redisson，不再使用此方法
     */
    @Deprecated
    private void releaseLock(String lockKey, String lockValue) {
        String currentValue = stringRedisTemplate.opsForValue().get(lockKey);
        if (lockValue.equals(currentValue)) {
            stringRedisTemplate.delete(lockKey);
        }
    }

    /**
     * 标准化页码
     * <p>
     * 页码为空或小于1时，默认为第1页。
     * </p>
     *
     * @param pageNum 原始页码
     * @return 标准化后的页码
     */
    private long normalizePage(Integer pageNum) {
        return pageNum == null || pageNum < 1 ? 1L : pageNum.longValue();
    }

    /**
     * 标准化每页大小
     * <p>
     * 每页大小为空或小于1时，默认为10条；超过100条时，限制为100条。
     * </p>
     *
     * @param pageSize 原始每页大小
     * @return 标准化后的每页大小
     */
    private long normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return 10L;
        }
        return Math.min(pageSize, 100);
    }

    /**
     * 去除字符串首尾空格，空字符串转为null
     * <p>
     * 用于清理用户输入的备注、原因等字段。
     * </p>
     *
     * @param value 原始字符串
     * @return 修剪后的字符串，空字符串返回null
     */
    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
