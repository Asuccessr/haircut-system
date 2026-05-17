package com.lin.hsreview.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class MerchantReviewStatVO {

    private Long merchantId;
    private Integer reviewCount;
    private BigDecimal avgScore;
    private Integer score1Count;
    private Integer score2Count;
    private Integer score3Count;
    private Integer score4Count;
    private Integer score5Count;
    private Integer mediaReviewCount;
    private LocalDateTime updatedAt;
}
