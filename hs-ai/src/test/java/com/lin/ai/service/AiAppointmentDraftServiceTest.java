package com.lin.ai.service;

import com.lin.ai.client.CatalogClient;
import com.lin.ai.client.dto.ServiceDetailDTO;
import com.lin.ai.domain.dto.DraftAppointmentToolInput;
import com.lin.ai.domain.vo.AiAppointmentDraftState;
import com.lin.ai.domain.vo.AiDraftToolResult;
import com.lin.ai.exception.AiBizException;
import com.lin.common.utils.ApiResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiAppointmentDraftServiceTest {

    @Mock
    private AiChatRedisService chatRedisService;

    @Mock
    private CatalogClient catalogClient;

    private AiAppointmentDraftService draftService;

    @BeforeEach
    void setUp() {
        this.draftService = new AiAppointmentDraftService(this.chatRedisService, this.catalogClient);
    }

    @Test
    void saveDraftShouldReturnMissingFieldsWhenDraftIncomplete() {
        when(this.chatRedisService.getDraft("session-1")).thenReturn(null);

        DraftAppointmentToolInput input = new DraftAppointmentToolInput();
        input.setAppointmentDate(LocalDate.now().plusDays(1));

        AiDraftToolResult result = this.draftService.saveDraft("session-1", input);

        assertThat(result.getReady()).isFalse();
        assertThat(result.getMissingFields()).contains("serviceId", "startTime");
        assertThat(result.getMessage()).contains("还缺");
    }

    @Test
    void validateAndBuildCreateCommandShouldRejectUnsupportedHomeService() {
        AiAppointmentDraftState state = new AiAppointmentDraftState();
        state.setServiceId(11L);
        state.setAppointmentDate(LocalDate.now().plusDays(1));
        state.setStartTime(LocalTime.of(10, 0));
        state.setIsHomeService(1);
        state.setAddressSnapshot("北京市海淀区");
        state.setContactName("张三");
        state.setContactPhone("13800000000");
        state.setUpdatedAt(LocalDateTime.now());

        ServiceDetailDTO detailDTO = new ServiceDetailDTO();
        detailDTO.setSupportHomeService(0);
        when(this.catalogClient.getServiceDetail(11L)).thenReturn(ApiResponse.success("ok", detailDTO));

        assertThatThrownBy(() -> this.draftService.validateAndBuildCreateCommand(state))
                .isInstanceOf(AiBizException.class)
                .hasMessageContaining("不支持上门");
    }
}
