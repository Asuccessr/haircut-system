package com.lin.ai.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiMemoryProfileVO {

    private String sessionId;
    private String memorySummary;
    private Integer monthlyQuota;
    private Integer usedQuota;
    private Integer remainingQuota;
    private Long shortTermMessageCount;
    private AiAppointmentDraftViewVO draft;
    private LocalDateTime lastSummarizedAt;
}
