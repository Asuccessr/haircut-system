package com.lin.hsreview.domain.vo;

import lombok.Data;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;
import java.util.List;

@Data
@SuperBuilder
public class ReviewListItemVO {

    private Long reviewId;
    private Long orderId;
    private Long userId;
    private Long merchantId;
    private Long serviceId;
    private String serviceName;
    private String coverUrl;
    private Integer overallScore;
    private Integer serviceScore;
    private Integer attitudeScore;
    private Integer environmentScore;
    private Integer onTimeScore;
    private String content;
    private Integer hasMedia;
    private Integer anonymousFlag;
    private String status;
    private String nickname;
    private String avatar;
    private List<String> mediaUrls;
    private ReviewReplyVO reply;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
