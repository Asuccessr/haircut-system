package com.lin.ai.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiDraftToolResult {

    private Boolean ready;
    private String message;
    private List<String> missingFields;
    private AiAppointmentDraftViewVO draft;
}
