package com.lin.ai.domain.vo;

import com.lin.ai.client.dto.AppointmentDetailDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiDraftSubmitResult {

    private Boolean success;
    private String message;
    private AppointmentDetailDTO appointment;
    private AiAppointmentDraftViewVO draft;
}
