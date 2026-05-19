package com.lin.hsappointment;

import com.lin.hsappointment.client.CatalogClient;
import com.lin.hsappointment.client.TradeClient;
import com.lin.hsappointment.client.UserClient;
import com.lin.hsappointment.client.dto.TradeAppointmentOrderDTO;
import com.lin.hsappointment.client.dto.UserCurrentInfoDTO;
import com.lin.hsappointment.domain.dto.AppointmentQueryDTO;
import com.lin.hsappointment.domain.vo.AppointmentListItemVO;
import com.lin.hsappointment.response.ApiResponse;
import com.lin.hsappointment.response.PageResult;
import com.lin.hsappointment.service.IAppointmentRecordService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
        "spring.cloud.bootstrap.enabled=false",
        "spring.cloud.nacos.config.enabled=false",
        "spring.cloud.nacos.config.import-check.enabled=false",
        "spring.cloud.nacos.discovery.enabled=false",
        "spring.config.import="
})
@ActiveProfiles("test")
class AppointmentRecordServiceIntegrationTest {

    @Autowired
    private IAppointmentRecordService appointmentRecordService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockBean
    private CatalogClient catalogClient;

    @MockBean
    private TradeClient tradeClient;

    @MockBean
    private UserClient userClient;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("""
                create table if not exists appointment_record (
                    id bigint primary key,
                    appointment_no varchar(64),
                    user_id bigint,
                    merchant_id bigint,
                    service_id bigint,
                    appointment_date date,
                    start_time timestamp,
                    end_time timestamp,
                    duration int,
                    is_home_service int,
                    address_id bigint,
                    address_snapshot varchar(255),
                    contact_name varchar(64),
                    contact_phone varchar(32),
                    user_remark varchar(255),
                    merchant_remark varchar(255),
                    status varchar(32),
                    source varchar(32),
                    cancelled_by varchar(32),
                    cancelled_reason varchar(255),
                    created_at timestamp,
                    updated_at timestamp
                )
                """);
        jdbcTemplate.update("delete from appointment_record");

        seedAppointment(5001L, "APT5001", 3001L, 88L, 9001L, LocalDateTime.of(2026, 6, 18, 15, 0), "CONFIRMED");
        seedAppointment(5002L, "APT5002", 3001L, 89L, 9002L, LocalDateTime.of(2026, 6, 17, 10, 0), "PENDING_CONFIRM");

        UserCurrentInfoDTO currentUser = new UserCurrentInfoDTO();
        currentUser.setId(3001L);
        when(userClient.getCurrentUserInfo()).thenReturn(ApiResponse.success("success", currentUser));

        TradeAppointmentOrderDTO tradeOrder = new TradeAppointmentOrderDTO();
        tradeOrder.setOrderId(7001L);
        tradeOrder.setAppointmentId(5001L);
        tradeOrder.setOrderNo("ORD7001");
        tradeOrder.setStatus("PAID");
        when(tradeClient.listOrdersByAppointmentIds(List.of(5001L, 5002L)))
                .thenReturn(ApiResponse.success("success", Map.of(5001L, tradeOrder)));
    }

    @Test
    void shouldEnrichMyAppointmentsWithLinkedTradeOrder() {
        AppointmentQueryDTO queryDTO = new AppointmentQueryDTO();
        queryDTO.setPageNum(1);
        queryDTO.setPageSize(10);

        PageResult<AppointmentListItemVO> result = appointmentRecordService.getMyAppointments(queryDTO);

        Assertions.assertEquals(2, result.getItems().size());
        AppointmentListItemVO first = result.getItems().get(0);
        Assertions.assertEquals(5001L, first.getAppointmentId());
        Assertions.assertEquals(7001L, first.getTradeOrderId());
        Assertions.assertEquals("ORD7001", first.getTradeOrderNo());
        Assertions.assertEquals("PAID", first.getTradeOrderStatus());

        AppointmentListItemVO second = result.getItems().get(1);
        Assertions.assertEquals(5002L, second.getAppointmentId());
        Assertions.assertNull(second.getTradeOrderId());
        Assertions.assertNull(second.getTradeOrderStatus());
    }

    private void seedAppointment(Long id, String appointmentNo, Long userId, Long merchantId, Long serviceId,
                                 LocalDateTime startTime, String status) {
        jdbcTemplate.update(
                "insert into appointment_record(id, appointment_no, user_id, merchant_id, service_id, appointment_date, start_time, end_time, duration, is_home_service, address_id, address_snapshot, contact_name, contact_phone, user_remark, merchant_remark, status, source, cancelled_by, cancelled_reason, created_at, updated_at) " +
                        "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                id,
                appointmentNo,
                userId,
                merchantId,
                serviceId,
                startTime.toLocalDate(),
                Timestamp.valueOf(startTime),
                Timestamp.valueOf(startTime.plusMinutes(60)),
                60,
                0,
                null,
                null,
                null,
                null,
                "按时到店",
                null,
                status,
                "USER",
                null,
                null,
                Timestamp.valueOf(startTime.minusDays(1)),
                Timestamp.valueOf(startTime.minusDays(1))
        );
    }
}
