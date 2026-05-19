package com.lin.coupon;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lin.coupon.client.MerchantPolicyClient;
import com.lin.coupon.client.UserClient;
import com.lin.coupon.client.dto.MerchantPlatformCouponPreferenceDTO;
import com.lin.coupon.client.dto.UserCurrentInfoDTO;
import com.lin.coupon.response.ApiResponse;
import com.lin.coupon.service.CouponClaimConsumer;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.cloud.bootstrap.enabled=false",
        "spring.cloud.nacos.config.enabled=false",
        "spring.cloud.nacos.config.import-check.enabled=false",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.config.import="
})
@AutoConfigureMockMvc
class CouponControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CouponClaimConsumer couponClaimConsumer;

    @MockBean
    private UserClient userClient;

    @MockBean
    private MerchantPolicyClient merchantPolicyClient;

    @MockBean
    private RabbitTemplate rabbitTemplate;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("delete from coupon_operation_log");
        jdbcTemplate.update("delete from user_coupon");
        jdbcTemplate.update("delete from coupon_template");

        jdbcTemplate.update(
                "insert into coupon_template(id, merchant_id, title, coupon_type, threshold_amount, discount_amount, discount_rate, total_stock, issued_stock, used_stock, receive_limit_per_user, issue_mode, valid_type, start_time, end_time, valid_days, issue_start_time, issue_end_time, status, deleted, created_by, updated_by, created_at, updated_at) " +
                        "values (101, 2001, '新客到店券', 1, 100.00, 20.00, null, 5, 0, 0, 1, 'NORMAL', 1, TIMESTAMP '2026-05-01 00:00:00', TIMESTAMP '2026-05-31 23:59:59', null, CURRENT_TIMESTAMP - 1 DAY, CURRENT_TIMESTAMP + 7 DAY, 1, 0, 9001, 9001, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)"
        );
        jdbcTemplate.update(
                "insert into coupon_template(id, merchant_id, title, coupon_type, threshold_amount, discount_amount, discount_rate, total_stock, issued_stock, used_stock, receive_limit_per_user, issue_mode, valid_type, start_time, end_time, valid_days, issue_start_time, issue_end_time, status, deleted, created_by, updated_by, created_at, updated_at) " +
                        "values (102, 0, '平台通用券', 3, 0.00, 15.00, null, -1, 0, 0, 1, 'NORMAL', 3, null, null, 7, CURRENT_TIMESTAMP - 1 DAY, CURRENT_TIMESTAMP + 7 DAY, 1, 0, 9001, 9001, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)"
        );
        jdbcTemplate.update(
                "insert into coupon_template(id, merchant_id, title, coupon_type, threshold_amount, discount_amount, discount_rate, total_stock, issued_stock, used_stock, receive_limit_per_user, issue_mode, valid_type, start_time, end_time, valid_days, issue_start_time, issue_end_time, status, deleted, created_by, updated_by, created_at, updated_at) " +
                        "values (103, 2001, '秒杀新客券', 1, 100.00, 30.00, null, 2, 0, 0, 1, 'SECKILL', 1, TIMESTAMP '2026-05-01 00:00:00', TIMESTAMP '2026-05-31 23:59:59', null, CURRENT_TIMESTAMP - 1 DAY, CURRENT_TIMESTAMP + 7 DAY, 1, 0, 9001, 9001, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)"
        );
        when(merchantPolicyClient.getPlatformCouponPreference(2001L)).thenReturn(ApiResponse.success("ok",
                buildMerchantPreferenceResponse(2001L, true)));
    }

    @Test
    void shouldReturnAvailableTemplatesForAnonymousVisitor() throws Exception {
        when(userClient.getCurrentUserInfo()).thenReturn(null);

        mockMvc.perform(get("/coupons/templates/available")
                        .param("merchantId", "2001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].templateId").value(101))
                .andExpect(jsonPath("$.data[0].isClaimed").value(false))
                .andExpect(jsonPath("$.data[1].templateId").value(102))
                .andExpect(jsonPath("$.data[1].isClaimed").value(false));
    }

    @Test
    void shouldMarkTemplateClaimedForLoggedInUserAfterReceiveLimitReached() throws Exception {
        when(userClient.getCurrentUserInfo()).thenReturn(buildCurrentUserResponse(3001L, "USER"));
        jdbcTemplate.update(
                "insert into user_coupon(id, user_id, template_id, merchant_id, title, coupon_type, threshold_amount, discount_amount, discount_rate, valid_start_time, valid_end_time, status, order_no, locked_at, used_at, expired_at, source, version, created_at, updated_at) " +
                        "values (1001, 3001, 101, 2001, '新客到店券', 1, 100.00, 20.00, null, TIMESTAMP '2026-05-01 00:00:00', TIMESTAMP '2026-05-31 23:59:59', 0, null, null, null, null, 'USER_CLAIM', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)"
        );
        jdbcTemplate.update("update coupon_template set issued_stock = 1 where id = 101");

        mockMvc.perform(get("/coupons/templates/available")
                        .param("merchantId", "2001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].templateId").value(101))
                .andExpect(jsonPath("$.data[0].isClaimed").value(true));
    }

    @Test
    void shouldHidePlatformTemplateWhenMerchantDisablesPlatformCoupons() throws Exception {
        when(userClient.getCurrentUserInfo()).thenReturn(null);
        when(merchantPolicyClient.getPlatformCouponPreference(2001L)).thenReturn(ApiResponse.success("ok",
                buildMerchantPreferenceResponse(2001L, false)));

        mockMvc.perform(get("/coupons/templates/available")
                        .param("merchantId", "2001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].templateId").value(101));
    }

    @Test
    void shouldRejectClaimWhenCurrentUserIsMissing() throws Exception {
        when(userClient.getCurrentUserInfo()).thenReturn(null);

        mockMvc.perform(post("/coupons/claim")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("templateId", 101))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(40101));
    }

    @Test
    void shouldClaimCouponAndIncreaseIssuedStockForLoggedInUser() throws Exception {
        when(userClient.getCurrentUserInfo()).thenReturn(buildCurrentUserResponse(3002L, "USER"));

        mockMvc.perform(post("/coupons/claim")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("templateId", 101))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.requestStatus").value("SUCCESS"));

        Integer issuedStock = jdbcTemplate.queryForObject(
                "select issued_stock from coupon_template where id = 101",
                Integer.class
        );
        Integer couponCount = jdbcTemplate.queryForObject(
                "select count(*) from user_coupon where user_id = 3002 and template_id = 101",
                Integer.class
        );
        Integer logCount = jdbcTemplate.queryForObject(
                "select count(*) from coupon_operation_log where template_id = 101 and user_id = 3002 and operation_type = 'CLAIM'",
                Integer.class
        );

        Assertions.assertEquals(1, issuedStock);
        Assertions.assertEquals(1, couponCount);
        Assertions.assertEquals(1, logCount);
    }

    @Test
    void shouldKeepPlatformCouponsInGeneralCouponListButFilterThemOutForMerchantContext() throws Exception {
        when(userClient.getCurrentUserInfo()).thenReturn(buildCurrentUserResponse(3005L, "USER"));
        when(merchantPolicyClient.getPlatformCouponPreference(2001L)).thenReturn(ApiResponse.success("ok",
                buildMerchantPreferenceResponse(2001L, false)));
        jdbcTemplate.update(
                "insert into user_coupon(id, user_id, template_id, merchant_id, title, coupon_type, threshold_amount, discount_amount, discount_rate, valid_start_time, valid_end_time, status, order_no, locked_at, used_at, expired_at, source, version, created_at, updated_at) " +
                        "values (2001, 3005, 101, 2001, '新客到店券', 1, 100.00, 20.00, null, CURRENT_TIMESTAMP - 1 DAY, CURRENT_TIMESTAMP + 7 DAY, 0, null, null, null, null, 'USER_CLAIM', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)"
        );
        jdbcTemplate.update(
                "insert into user_coupon(id, user_id, template_id, merchant_id, title, coupon_type, threshold_amount, discount_amount, discount_rate, valid_start_time, valid_end_time, status, order_no, locked_at, used_at, expired_at, source, version, created_at, updated_at) " +
                        "values (2002, 3005, 102, 0, '平台通用券', 3, 0.00, 15.00, null, CURRENT_TIMESTAMP - 1 DAY, CURRENT_TIMESTAMP + 7 DAY, 0, null, null, null, null, 'USER_CLAIM', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)"
        );

        mockMvc.perform(get("/coupons/my-coupons")
                        .param("status", "0")
                        .param("pageNum", "1")
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(2));

        mockMvc.perform(get("/coupons/my-coupons")
                        .param("status", "0")
                        .param("merchantId", "2001")
                        .param("pageNum", "1")
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items.length()").value(1))
                .andExpect(jsonPath("$.data.items[0].merchantId").value(2001));
    }

    @Test
    void shouldRejectMerchantSeckillTemplateCreation() throws Exception {
        when(userClient.getMerchantId()).thenReturn(2001L);
        when(userClient.getCurrentUserInfo()).thenReturn(buildCurrentUserResponse(5001L, "MERCHANT"));

        mockMvc.perform(post("/merchant/coupons/templates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "商家秒杀券",
                                "couponType", 1,
                                "thresholdAmount", 100,
                                "discountAmount", 20,
                                "totalStock", 50,
                                "receiveLimitPerUser", 1,
                                "issueMode", "SECKILL",
                                "validType", 1,
                                "startTime", "2026-05-20T00:00:00",
                                "endTime", "2026-05-31T23:59:59",
                                "issueStartTime", "2026-05-18T00:00:00",
                                "issueEndTime", "2026-05-31T23:59:59"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(40001));
    }

    @Test
    void shouldRejectMerchantSeckillTemplatePublish() throws Exception {
        when(userClient.getMerchantId()).thenReturn(2001L);
        when(userClient.getCurrentUserInfo()).thenReturn(buildCurrentUserResponse(5001L, "MERCHANT"));

        mockMvc.perform(put("/merchant/coupons/templates/103/publish"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(40901));
    }

    @Test
    void shouldAcceptSeckillClaimAndCompleteThroughAsyncConsumer() throws Exception {
        when(userClient.getCurrentUserInfo()).thenReturn(buildCurrentUserResponse(3003L, "USER"));

        String response = mockMvc.perform(post("/coupons/claim")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("templateId", 103))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.requestStatus").value("PROCESSING"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        @SuppressWarnings("unchecked")
        Map<String, Object> body = objectMapper.readValue(response, Map.class);
        @SuppressWarnings("unchecked")
        Map<String, Object> data = (Map<String, Object>) body.get("data");
        String requestId = String.valueOf(data.get("requestId"));

        ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
        verify(rabbitTemplate).convertAndSend(eq("coupon.claim.exchange"), eq("coupon.claim"), payloadCaptor.capture());
        couponClaimConsumer.consume(payloadCaptor.getValue());

        mockMvc.perform(get("/coupons/claim-requests/{requestId}", requestId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.requestStatus").value("SUCCESS"));

        Integer couponCount = jdbcTemplate.queryForObject(
                "select count(*) from user_coupon where user_id = 3003 and template_id = 103",
                Integer.class
        );
        Integer issuedStock = jdbcTemplate.queryForObject(
                "select issued_stock from coupon_template where id = 103",
                Integer.class
        );
        Assertions.assertEquals(1, couponCount);
        Assertions.assertEquals(1, issuedStock);
    }

    private ApiResponse<UserCurrentInfoDTO> buildCurrentUserResponse(Long userId, String... roleCodes) {
        UserCurrentInfoDTO currentUser = new UserCurrentInfoDTO();
        currentUser.setId(userId);
        currentUser.setRoleCodes(List.of(roleCodes));
        return ApiResponse.success("success", currentUser);
    }

    private MerchantPlatformCouponPreferenceDTO buildMerchantPreferenceResponse(Long merchantId, boolean allowPlatformCoupons) {
        MerchantPlatformCouponPreferenceDTO response = new MerchantPlatformCouponPreferenceDTO();
        response.setMerchantId(merchantId);
        response.setAllowPlatformCoupons(allowPlatformCoupons);
        return response;
    }
}
