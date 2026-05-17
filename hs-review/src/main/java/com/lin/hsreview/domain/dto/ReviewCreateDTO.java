package com.lin.hsreview.domain.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class ReviewCreateDTO {

    @NotNull(message = "订单ID不能为空")
    private Long orderId;

    @NotNull(message = "总体评分不能为空")
    @Min(value = 1, message = "总体评分必须在1到5之间")
    @Max(value = 5, message = "总体评分必须在1到5之间")
    private Integer overallScore;

    @Min(value = 1, message = "服务评分必须在1到5之间")
    @Max(value = 5, message = "服务评分必须在1到5之间")
    private Integer serviceScore;

    @Min(value = 1, message = "态度评分必须在1到5之间")
    @Max(value = 5, message = "态度评分必须在1到5之间")
    private Integer attitudeScore;

    @Min(value = 1, message = "环境评分必须在1到5之间")
    @Max(value = 5, message = "环境评分必须在1到5之间")
    private Integer environmentScore;

    @Min(value = 1, message = "准时评分必须在1到5之间")
    @Max(value = 5, message = "准时评分必须在1到5之间")
    private Integer onTimeScore;

    @Size(max = 1000, message = "评价内容最多1000个字符")
    private String content;

    @Size(max = 9, message = "评价图片最多上传9张")
    private List<String> mediaUrls;

    private Integer anonymousFlag;
}
