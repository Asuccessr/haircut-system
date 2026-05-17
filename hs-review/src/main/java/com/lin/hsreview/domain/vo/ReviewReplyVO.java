package com.lin.hsreview.domain.vo;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ReviewReplyVO {

    private Long replyId;
    private Long merchantId;
    private String content;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
