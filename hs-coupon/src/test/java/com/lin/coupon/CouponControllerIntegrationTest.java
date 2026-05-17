package com.lin.coupon;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lin.coupon.client.UserClient;
import com.lin.coupon.client.dto.UserCurrentInfoDTO;
import com.lin.coupon.response.ApiResponse;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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

    @MockBean
    private UserClient userClient;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("delete from coupon_operation_log");
        jdbcTemplate.update("delete from user_coupon");
        jdbcTemplate.update("delete from coupon_template");

        jdbcTemplate.update(
                "insert into coupon_template(id, merchant_id, title, coupon_type, threshold_amount, discount_amount, discount_rate, total_stock, issued_stock, used_stock, receive_limit_per_user, valid_type, start_time, end_time, valid_days, issue_start_time, issue_end_time, status, deleted, created_by, updated_by, created_at, updated_at) " +
                        "values (101, 2001, '新客到店券', 1, 100.00, 20.00, null, 5, 0, 0, 1, 1, TIMESTAMP '2026-05-01 00:00:00', TIMESTAMP '2026-05-31 23:59:59', null, CURRENT_TIMESTAMP - 1 DAY, CURRENT_TIMESTAMP + 7 DAY, 1, 0, 9001, 9001, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)"
        );
        jdbcTemplate.update(
                "insert into coupon_template(id, merchant_id, title, coupon_type, threshold_amount, discount_amount, discount_rate, total_stock, issued_stock, used_stock, receive_limit_per_user, valid_type, start_time, end_time, valid_days, issue_start_time, issue_end_time, status, deleted, created_by, updated_by, created_at, updated_at) " +
                        "values (102, 0, '平台通用券', 3, 0.00, 15.00, null, -1, 0, 0, 1, 3, null, null, 7, CURRENT_TIMESTAMP - 1 DAY, CURRENT_TIMESTAMP + 7 DAY, 1, 0, 9001, 9001, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)"
        );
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
                .andExpect(jsonPath("$.code").value(200));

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

    private ApiResponse<UserCurrentInfoDTO> buildCurrentUserResponse(Long userId, String... roleCodes) {
        UserCurrentInfoDTO currentUser = new UserCurrentInfoDTO();
        currentUser.setId(userId);
        currentUser.setRoleCodes(List.of(roleCodes));
        return ApiResponse.success("success", currentUser);
    }
}
