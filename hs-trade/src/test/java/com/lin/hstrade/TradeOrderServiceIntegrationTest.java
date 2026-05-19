package com.lin.hstrade;

import com.lin.hstrade.client.AppointmentClient;
import com.lin.hstrade.client.CatalogClient;
import com.lin.hstrade.client.CouponClient;
import com.lin.hstrade.client.UserClient;
import com.lin.hstrade.client.dto.AppointmentDTO;
import com.lin.hstrade.client.dto.CatalogServiceDTO;
import com.lin.hstrade.client.dto.CouponCalculationDTO;
import com.lin.hstrade.client.dto.CouponLockDTO;
import com.lin.hstrade.client.dto.CouponRollbackDTO;
import com.lin.hstrade.client.dto.UserCurrentInfoDTO;
import com.lin.hstrade.domain.dto.AdminOrderQueryDTO;
import com.lin.hstrade.domain.dto.AdminRefundApproveDTO;
import com.lin.hstrade.domain.dto.MerchantOrderQueryDTO;
import com.lin.hstrade.domain.dto.OrderCancelDTO;
import com.lin.hstrade.domain.dto.OrderCreateDTO;
import com.lin.hstrade.domain.dto.OrderPayDTO;
import com.lin.hstrade.domain.dto.OrderRefundDTO;
import com.lin.hstrade.domain.dto.PaymentCallbackDTO;
import com.lin.hstrade.domain.po.TradeOrder;
import com.lin.hstrade.domain.vo.InternalAppointmentOrderVO;
import com.lin.hstrade.domain.vo.InternalTradeOrderVO;
import com.lin.hstrade.domain.vo.MerchantOrderListItemVO;
import com.lin.hstrade.domain.vo.OrderCreateVO;
import com.lin.hstrade.domain.vo.OrderDetailVO;
import com.lin.hstrade.domain.vo.PayVO;
import com.lin.hstrade.domain.vo.RefundVO;
import com.lin.hstrade.exception.TradeBizException;
import com.lin.hstrade.exception.TradeErrorCode;
import com.lin.hstrade.response.ApiResponse;
import com.lin.hstrade.response.PageResult;
import com.lin.hstrade.service.TradeOrderCloseConsumer;
import com.lin.hstrade.service.TradeOrderCreateConsumer;
import com.lin.hstrade.service.ITradeOrderService;
import com.lin.hstrade.service.TradeSnapshot;
import com.lin.hstrade.service.impl.TradeOrderItemServiceImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
        "spring.cloud.bootstrap.enabled=false",
        "spring.cloud.nacos.config.enabled=false",
        "spring.cloud.nacos.config.import-check.enabled=false",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.config.import="
})
@ActiveProfiles("test")
class TradeOrderServiceIntegrationTest {

    @Autowired
    private ITradeOrderService tradeOrderService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TradeOrderCreateConsumer tradeOrderCreateConsumer;

    @Autowired
    private TradeOrderCloseConsumer tradeOrderCloseConsumer;

    @MockBean
    private UserClient userClient;

    @MockBean
    private AppointmentClient appointmentClient;

    @MockBean
    private CatalogClient catalogClient;

    @MockBean
    private CouponClient couponClient;

    @MockBean
    private StringRedisTemplate stringRedisTemplate;

    @MockBean
    private RabbitTemplate rabbitTemplate;

    @MockBean
    private RedissonClient redissonClient;

    @SpyBean
    private TradeOrderItemServiceImpl orderItemService;

    private Map<String, String> redisLocks;
    private RLock orderLock;

    @BeforeEach
    void setUp() {
        reset(userClient, appointmentClient, catalogClient, couponClient, stringRedisTemplate,
                rabbitTemplate, redissonClient, orderItemService);
        cleanupTables();

        redisLocks = new HashMap<>();
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> valueOperations = mock(ValueOperations.class);
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(any(String.class), any(String.class), any(Duration.class)))
                .thenAnswer(invocation -> redisLocks.putIfAbsent(invocation.getArgument(0), invocation.getArgument(1)) == null);
        doAnswer(invocation -> {
            redisLocks.put(invocation.getArgument(0), invocation.getArgument(1));
            return null;
        }).when(valueOperations).set(any(String.class), any(String.class), any(Duration.class));
        when(valueOperations.get(any(String.class)))
                .thenAnswer(invocation -> redisLocks.get(invocation.getArgument(0)));
        when(stringRedisTemplate.delete(any(String.class)))
                .thenAnswer(invocation -> redisLocks.remove(invocation.getArgument(0)) != null);

        orderLock = mock(RLock.class);
        when(redissonClient.getLock(anyString())).thenReturn(orderLock);
        try {
            when(orderLock.tryLock(anyLong(), any(TimeUnit.class))).thenReturn(true);
        } catch (InterruptedException exception) {
            throw new IllegalStateException(exception);
        }
        when(orderLock.isHeldByCurrentThread()).thenReturn(true);

        stubCurrentUser(3001L, "USER");
        when(userClient.getMerchantId()).thenReturn(2001L);
        when(appointmentClient.getAppointment(anyLong()))
                .thenAnswer(invocation -> ApiResponse.success("success", buildAppointment(invocation.getArgument(0), 3001L, 2001L, 6001L)));
        when(catalogClient.getServiceDetail(anyLong()))
                .thenAnswer(invocation -> ApiResponse.success("success", buildService(invocation.getArgument(0), 2001L, new BigDecimal("100.00"))));
        when(couponClient.calculateSelected(any()))
                .thenReturn(ApiResponse.success("success", buildCouponCalculation(7001L, new BigDecimal("20.00"), new BigDecimal("80.00"), "NORMAL")));
        when(couponClient.lockCoupon(any(CouponLockDTO.class)))
                .thenReturn(ApiResponse.success("success", true));
        when(couponClient.consumeCoupon(any(CouponLockDTO.class)))
                .thenReturn(ApiResponse.success("success", true));
        when(couponClient.rollbackCoupon(any(CouponRollbackDTO.class)))
                .thenReturn(ApiResponse.success("success", true));
    }

    @Test
    void shouldCreateOrderWithoutCoupon() {
        OrderCreateDTO request = new OrderCreateDTO();
        request.setAppointmentId(5001L);
        request.setUserRemark("  请准时上门  ");

        OrderCreateVO result = tradeOrderService.createOrder(request);

        TradeOrder saved = tradeOrderService.getById(result.getOrderId());
        Assertions.assertNotNull(result.getOrderId());
        Assertions.assertEquals("PENDING_PAYMENT", result.getStatus());
        Assertions.assertEquals(new BigDecimal("100.00"), saved.getTotalAmount());
        Assertions.assertEquals(new BigDecimal("0.00"), saved.getDiscountAmount());
        Assertions.assertEquals(new BigDecimal("100.00"), saved.getPayableAmount());
        Assertions.assertNull(saved.getCouponId());
        Assertions.assertEquals("请准时上门", saved.getUserRemark());
        Assertions.assertEquals(1, count("trade_order_item"));
        Assertions.assertEquals(1, count("trade_order_log"));
    }

    @Test
    void shouldCreateOrderWithCouponAndPersistDiscount() {
        OrderCreateDTO request = new OrderCreateDTO();
        request.setAppointmentId(5001L);
        request.setCouponId(7001L);

        OrderCreateVO result = tradeOrderService.createOrder(request);

        TradeOrder saved = tradeOrderService.getById(result.getOrderId());
        Assertions.assertEquals(Long.valueOf(7001L), saved.getCouponId());
        Assertions.assertEquals(new BigDecimal("20.00"), saved.getDiscountAmount());
        Assertions.assertEquals(new BigDecimal("80.00"), saved.getPayableAmount());
        verify(couponClient, times(1)).lockCoupon(any(CouponLockDTO.class));
    }

    @Test
    void shouldAcceptAsyncCreateRequestForSeckillCouponAndFinishViaConsumer() {
        when(couponClient.calculateSelected(any()))
                .thenReturn(ApiResponse.success("success",
                        buildCouponCalculation(7001L, new BigDecimal("20.00"), new BigDecimal("80.00"), "SECKILL")));

        OrderCreateDTO request = new OrderCreateDTO();
        request.setAppointmentId(5001L);
        request.setCouponId(7001L);

        OrderCreateVO accepted = tradeOrderService.createOrder(request);

        Assertions.assertEquals("PROCESSING", accepted.getRequestStatus());
        Assertions.assertNotNull(accepted.getRequestId());
        Assertions.assertEquals(0, count("trade_order"));

        ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
        verify(rabbitTemplate).convertAndSend(eq("trade.order.create.exchange"), eq("trade.order.create"), payloadCaptor.capture());
        tradeOrderCreateConsumer.consume(payloadCaptor.getValue());

        OrderCreateVO result = tradeOrderService.getCreateRequestStatus(accepted.getRequestId());
        Assertions.assertEquals("SUCCESS", result.getRequestStatus());
        Assertions.assertNotNull(result.getOrderId());
        Assertions.assertEquals(1, count("trade_order"));
    }

    @Test
    void shouldRollbackCouponSafelyWhenCreateOrderFails() {
        doThrow(TradeErrorCode.SAVE_FAILED.toException())
                .when(orderItemService)
                .saveSnapshotItem(anyLong(), any(TradeSnapshot.class), any(LocalDateTime.class));
        when(couponClient.rollbackCoupon(any(CouponRollbackDTO.class)))
                .thenThrow(new RuntimeException("rollback failed"));

        OrderCreateDTO request = new OrderCreateDTO();
        request.setAppointmentId(5001L);
        request.setCouponId(7001L);

        TradeBizException exception = Assertions.assertThrows(TradeBizException.class, () -> tradeOrderService.createOrder(request));

        Assertions.assertEquals(50002, exception.getCode());
        Assertions.assertEquals(0, count("trade_order"));
        verify(couponClient, times(1)).rollbackCoupon(any(CouponRollbackDTO.class));
    }

    @Test
    void shouldReturnExistingOrderWhenAppointmentAlreadyHasOrder() {
        seedOrder(101L, "ORD_EXIST", 3001L, 2001L, 5001L, "PENDING_PAYMENT", null,
                new BigDecimal("100.00"), new BigDecimal("0.00"), new BigDecimal("100.00"), new BigDecimal("0.00"));

        OrderCreateDTO request = new OrderCreateDTO();
        request.setAppointmentId(5001L);

        OrderCreateVO result = tradeOrderService.createOrder(request);

        Assertions.assertEquals(101L, result.getOrderId());
        Assertions.assertEquals(1, count("trade_order"));
        verify(couponClient, never()).lockCoupon(any(CouponLockDTO.class));
    }

    @Test
    void shouldReuseExistingActivePaymentRecord() {
        seedOrder(201L, "ORD_PAYING", 3001L, 2001L, 5002L, "PENDING_PAYMENT", null,
                new BigDecimal("100.00"), new BigDecimal("0.00"), new BigDecimal("100.00"), new BigDecimal("0.00"));
        seedPaymentRecord(301L, 201L, "ORD_PAYING", "PAY_EXISTING", "PAYING", new BigDecimal("100.00"));

        OrderPayDTO request = new OrderPayDTO();
        request.setPayChannel("MOCK");

        PayVO result = tradeOrderService.payOrder(201L, request);

        Assertions.assertEquals("PAY_EXISTING", result.getPayNo());
        Assertions.assertEquals(1, count("trade_payment_record"));
    }

    @Test
    void shouldHandlePaymentSuccessCallbackIdempotently() {
        seedOrder(202L, "ORD_CALLBACK", 3001L, 2001L, 5003L, "PENDING_PAYMENT", 7001L,
                new BigDecimal("100.00"), new BigDecimal("20.00"), new BigDecimal("80.00"), new BigDecimal("0.00"));
        seedPaymentRecord(302L, 202L, "ORD_CALLBACK", "PAY_CALLBACK", "PAYING", new BigDecimal("80.00"));

        PaymentCallbackDTO callback = new PaymentCallbackDTO();
        callback.setPayNo("PAY_CALLBACK");
        callback.setSuccess(true);
        callback.setThirdPartyTradeNo("TP-001");
        callback.setNotifyContent("mock-success");

        tradeOrderService.handlePaymentCallback("MOCK", callback);
        tradeOrderService.handlePaymentCallback("MOCK", callback);

        Assertions.assertEquals("PAID", queryForString("select status from trade_order where id = 202"));
        Assertions.assertEquals(new BigDecimal("80.00"), queryForDecimal("select paid_amount from trade_order where id = 202"));
        Assertions.assertEquals("SUCCESS", queryForString("select pay_status from trade_payment_record where id = 302"));
        Assertions.assertEquals(1, count("trade_order_log"));
        verify(couponClient, times(1)).consumeCoupon(any(CouponLockDTO.class));
    }

    @Test
    void shouldAutoClosePendingOrderAndRollbackCouponAfterDelayMessage() {
        OrderCreateDTO request = new OrderCreateDTO();
        request.setAppointmentId(5001L);
        request.setCouponId(7001L);

        OrderCreateVO order = tradeOrderService.createOrder(request);
        OrderPayDTO payRequest = new OrderPayDTO();
        payRequest.setPayChannel("MOCK");
        PayVO pay = tradeOrderService.payOrder(order.getOrderId(), payRequest);
        Assertions.assertEquals("PAYING", pay.getPayStatus());

        ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
        verify(rabbitTemplate).convertAndSend(
                eq("trade.order.close.delay.exchange"),
                eq("trade.order.close.delay"),
                payloadCaptor.capture(),
                any(MessagePostProcessor.class)
        );
        tradeOrderCloseConsumer.consume(payloadCaptor.getValue());

        Assertions.assertEquals("CLOSED", queryForString("select status from trade_order where id = " + order.getOrderId()));
        Assertions.assertEquals("CLOSED", queryForString("select pay_status from trade_payment_record where order_id = " + order.getOrderId()));
        verify(couponClient, times(1)).rollbackCoupon(any(CouponRollbackDTO.class));
    }

    @Test
    void shouldRollbackCouponWhenCancelPendingOrder() {
        seedOrder(203L, "ORD_CANCEL", 3001L, 2001L, 5004L, "PENDING_PAYMENT", 7001L,
                new BigDecimal("100.00"), new BigDecimal("20.00"), new BigDecimal("80.00"), new BigDecimal("0.00"));

        OrderCancelDTO request = new OrderCancelDTO();
        request.setReason("用户改约");

        tradeOrderService.cancelOrder(203L, request);

        Assertions.assertEquals("CANCELLED", queryForString("select status from trade_order where id = 203"));
        Assertions.assertEquals("USER", queryForString("select cancelled_by from trade_order where id = 203"));
        Assertions.assertEquals(1, count("trade_order_log"));
        verify(couponClient, times(1)).rollbackCoupon(any(CouponRollbackDTO.class));
    }

    @Test
    void shouldApproveRefundAndUpdatePaymentAndOrder() {
        stubCurrentUser(9001L, "ADMIN");
        seedOrder(204L, "ORD_REFUND", 3001L, 2001L, 5005L, "REFUNDING", 7001L,
                new BigDecimal("100.00"), new BigDecimal("20.00"), new BigDecimal("80.00"), new BigDecimal("80.00"));
        seedPaymentRecord(303L, 204L, "ORD_REFUND", "PAY_REFUND", "SUCCESS", new BigDecimal("80.00"));
        seedRefundRecord(401L, 204L, "ORD_REFUND", "RF_PENDING", "PROCESSING", new BigDecimal("80.00"));

        AdminRefundApproveDTO request = new AdminRefundApproveDTO();
        request.setRemark("审核通过");

        RefundVO result = tradeOrderService.approveRefund(204L, request);

        Assertions.assertEquals("SUCCESS", result.getRefundStatus());
        Assertions.assertEquals("REFUNDED", queryForString("select status from trade_order where id = 204"));
        Assertions.assertEquals("REFUNDED", queryForString("select pay_status from trade_payment_record where id = 303"));
        Assertions.assertEquals("SUCCESS", queryForString("select refund_status from trade_refund_record where id = 401"));
        Assertions.assertTrue(queryForString("select third_party_refund_no from trade_refund_record where id = 401").startsWith("MOCK_REFUND_"));
        Assertions.assertEquals(1, count("trade_order_log"));
    }

    @Test
    void shouldQueryMerchantOrdersWithBatchLoadedItems() {
        seedOrder(205L, "ORD_M1", 3001L, 2001L, 5006L, "PAID", null,
                new BigDecimal("100.00"), new BigDecimal("0.00"), new BigDecimal("100.00"), new BigDecimal("100.00"));
        seedOrder(206L, "ORD_M2", 3002L, 2001L, 5007L, "CONFIRMED", null,
                new BigDecimal("120.00"), new BigDecimal("0.00"), new BigDecimal("120.00"), new BigDecimal("120.00"));
        seedOrderItem(501L, 205L, 6001L, "洗剪吹A", LocalDate.of(2026, 6, 2), LocalDateTime.of(2026, 6, 2, 10, 0));
        seedOrderItem(502L, 206L, 6002L, "洗剪吹B", LocalDate.of(2026, 6, 3), LocalDateTime.of(2026, 6, 3, 14, 0));

        MerchantOrderQueryDTO request = new MerchantOrderQueryDTO();
        request.setPageNum(1);
        request.setPageSize(10);

        PageResult<MerchantOrderListItemVO> result = tradeOrderService.queryMerchantOrders(request);

        Assertions.assertEquals(2, result.getItems().size());
        Assertions.assertEquals("ORD_M2", result.getItems().get(0).getOrderNo());
        Assertions.assertEquals(LocalDate.of(2026, 6, 3), result.getItems().get(0).getAppointmentDate());
        Assertions.assertEquals(LocalDateTime.of(2026, 6, 3, 14, 0), result.getItems().get(0).getStartTime());
    }

    @Test
    void shouldQueryAdminOrdersAndReturnDetailFields() {
        stubCurrentUser(9001L, "ADMIN");
        seedOrder(207L, "ORD_A1", 3001L, 2001L, 5008L, "PAID", null,
                new BigDecimal("100.00"), new BigDecimal("0.00"), new BigDecimal("100.00"), new BigDecimal("100.00"));
        seedOrderItem(503L, 207L, 6003L, "头皮护理", LocalDate.of(2026, 6, 4), LocalDateTime.of(2026, 6, 4, 16, 0));

        AdminOrderQueryDTO request = new AdminOrderQueryDTO();
        request.setMerchantId(2001L);

        PageResult<OrderDetailVO> result = tradeOrderService.queryAdminOrders(request);

        Assertions.assertEquals(1, result.getItems().size());
        OrderDetailVO detail = result.getItems().get(0);
        Assertions.assertEquals("头皮护理", detail.getServiceName());
        Assertions.assertEquals("https://img.example.com/6003.jpg", detail.getCoverUrl());
        Assertions.assertEquals(new BigDecimal("100.00"), detail.getPrice());
    }

    @Test
    void shouldGetInternalOrderDetail() {
        seedOrder(208L, "ORD_INTERNAL", 3001L, 2001L, 5009L, "COMPLETED", null,
                new BigDecimal("100.00"), new BigDecimal("0.00"), new BigDecimal("100.00"), new BigDecimal("100.00"));
        seedOrderItem(504L, 208L, 6004L, "染发", LocalDate.of(2026, 6, 5), LocalDateTime.of(2026, 6, 5, 9, 0));

        InternalTradeOrderVO result = tradeOrderService.getInternalOrderDetail(208L);

        Assertions.assertEquals(208L, result.getOrderId());
        Assertions.assertEquals(6004L, result.getServiceId());
        Assertions.assertEquals("染发", result.getServiceName());
        Assertions.assertEquals("COMPLETED", result.getStatus());
    }

    @Test
    void shouldQueryInternalOrdersByAppointmentIds() {
        seedOrder(209L, "ORD_A5001", 3001L, 2001L, 5001L, "PAID", null,
                new BigDecimal("100.00"), new BigDecimal("0.00"), new BigDecimal("100.00"), new BigDecimal("100.00"));
        seedOrder(210L, "ORD_A5002", 3001L, 2001L, 5002L, "CANCELLED", null,
                new BigDecimal("120.00"), new BigDecimal("0.00"), new BigDecimal("120.00"), new BigDecimal("0.00"));

        Map<Long, InternalAppointmentOrderVO> result = tradeOrderService.queryInternalOrdersByAppointmentIds(List.of(5001L, 5002L, 5003L));

        Assertions.assertEquals(2, result.size());
        Assertions.assertEquals("ORD_A5001", result.get(5001L).getOrderNo());
        Assertions.assertEquals("PAID", result.get(5001L).getStatus());
        Assertions.assertEquals("CANCELLED", result.get(5002L).getStatus());
    }

    private void cleanupTables() {
        jdbcTemplate.update("delete from trade_order_log");
        jdbcTemplate.update("delete from trade_refund_record");
        jdbcTemplate.update("delete from trade_payment_record");
        jdbcTemplate.update("delete from trade_order_item");
        jdbcTemplate.update("delete from trade_order");
    }

    private void stubCurrentUser(Long userId, String... roles) {
        UserCurrentInfoDTO currentUser = new UserCurrentInfoDTO();
        currentUser.setId(userId);
        currentUser.setRoleCodes(Arrays.asList(roles));
        when(userClient.getCurrentUserInfo()).thenReturn(ApiResponse.success("success", currentUser));
    }

    private AppointmentDTO buildAppointment(Long appointmentId, Long userId, Long merchantId, Long serviceId) {
        AppointmentDTO appointment = new AppointmentDTO();
        appointment.setAppointmentId(appointmentId);
        appointment.setUserId(userId);
        appointment.setMerchantId(merchantId);
        appointment.setServiceId(serviceId);
        appointment.setStatus("CONFIRMED");
        appointment.setAppointmentDate(LocalDate.of(2026, 6, 1));
        appointment.setStartTime(LocalDateTime.of(2026, 6, 1, 10, 0));
        appointment.setEndTime(LocalDateTime.of(2026, 6, 1, 11, 0));
        return appointment;
    }

    private CatalogServiceDTO buildService(Long serviceId, Long merchantId, BigDecimal price) {
        CatalogServiceDTO service = new CatalogServiceDTO();
        service.setServiceId(serviceId);
        service.setMerchantId(merchantId);
        service.setCategoryId(9001L);
        service.setServiceName("经典理发");
        service.setCoverUrl("https://img.example.com/" + serviceId + ".jpg");
        service.setPrice(price);
        service.setDuration(60);
        service.setSupportHomeService(0);
        service.setAuditStatus("APPROVED");
        service.setPublishStatus("PUBLISHED");
        return service;
    }

    private CouponCalculationDTO buildCouponCalculation(Long userCouponId, BigDecimal discountAmount,
                                                        BigDecimal actualPayAmount, String issueMode) {
        CouponCalculationDTO calculation = new CouponCalculationDTO();
        calculation.setUserCouponId(userCouponId);
        calculation.setDiscountAmount(discountAmount);
        calculation.setActualPayAmount(actualPayAmount);
        calculation.setIssueMode(issueMode);
        return calculation;
    }

    private void seedOrder(Long id, String orderNo, Long userId, Long merchantId, Long appointmentId, String status,
                           Long couponId, BigDecimal totalAmount, BigDecimal discountAmount,
                           BigDecimal payableAmount, BigDecimal paidAmount) {
        LocalDateTime now = LocalDateTime.of(2026, 6, (int) (id % 20 + 1), 10, 0);
        jdbcTemplate.update(
                "insert into trade_order(id, order_no, user_id, merchant_id, appointment_id, total_amount, discount_amount, payable_amount, paid_amount, status, coupon_id, pay_deadline, user_remark, cancelled_reason, cancelled_by, completed_time, closed_time, deleted, created_at, updated_at) " +
                        "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                id,
                orderNo,
                userId,
                merchantId,
                appointmentId,
                totalAmount,
                discountAmount,
                payableAmount,
                paidAmount,
                status,
                couponId,
                Timestamp.valueOf(now.plusMinutes(15)),
                null,
                null,
                null,
                "COMPLETED".equals(status) ? Timestamp.valueOf(now.plusDays(1)) : null,
                null,
                0,
                Timestamp.valueOf(now),
                Timestamp.valueOf(now)
        );
    }

    private void seedOrderItem(Long id, Long orderId, Long serviceId, String serviceName,
                               LocalDate appointmentDate, LocalDateTime startTime) {
        jdbcTemplate.update(
                "insert into trade_order_item(id, order_id, service_id, service_name, cover_url, category_id, price, duration, quantity, support_home_service, appointment_date, start_time, end_time, created_at) " +
                        "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                id,
                orderId,
                serviceId,
                serviceName,
                "https://img.example.com/" + serviceId + ".jpg",
                9001L,
                new BigDecimal("100.00"),
                60,
                1,
                0,
                appointmentDate,
                Timestamp.valueOf(startTime),
                Timestamp.valueOf(startTime.plusHours(1)),
                Timestamp.valueOf(startTime.minusDays(1))
        );
    }

    private void seedPaymentRecord(Long id, Long orderId, String orderNo, String payNo, String payStatus, BigDecimal payAmount) {
        LocalDateTime now = LocalDateTime.of(2026, 6, 1, 12, 0);
        jdbcTemplate.update(
                "insert into trade_payment_record(id, order_id, order_no, pay_no, pay_channel, pay_status, pay_amount, third_party_trade_no, client_ip, pay_time, notify_time, notify_content, fail_reason, created_at, updated_at) " +
                        "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                id,
                orderId,
                orderNo,
                payNo,
                "MOCK",
                payStatus,
                payAmount,
                null,
                "127.0.0.1",
                null,
                null,
                null,
                null,
                Timestamp.valueOf(now),
                Timestamp.valueOf(now)
        );
    }

    private void seedRefundRecord(Long id, Long orderId, String orderNo, String refundNo, String refundStatus, BigDecimal refundAmount) {
        LocalDateTime now = LocalDateTime.of(2026, 6, 1, 13, 0);
        jdbcTemplate.update(
                "insert into trade_refund_record(id, order_id, order_no, refund_no, refund_amount, refund_status, refund_reason, third_party_refund_no, apply_by, refund_time, fail_reason, created_at, updated_at) " +
                        "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                id,
                orderId,
                orderNo,
                refundNo,
                refundAmount,
                refundStatus,
                "用户申请退款",
                null,
                "USER",
                null,
                null,
                Timestamp.valueOf(now),
                Timestamp.valueOf(now)
        );
    }

    private int count(String tableName) {
        Integer count = jdbcTemplate.queryForObject("select count(*) from " + tableName, Integer.class);
        return count == null ? 0 : count;
    }

    private String queryForString(String sql) {
        return jdbcTemplate.queryForObject(sql, String.class);
    }

    private BigDecimal queryForDecimal(String sql) {
        return jdbcTemplate.queryForObject(sql, BigDecimal.class);
    }
}
