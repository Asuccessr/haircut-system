package com.lin.hsreview.domain.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 评价主表。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("review_record")
@ApiModel(value = "ReviewRecord", description = "评价主表")
public class ReviewRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("评价ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("订单ID")
    private Long orderId;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("商家ID")
    private Long merchantId;

    @ApiModelProperty("服务ID")
    private Long serviceId;

    @ApiModelProperty("总体评分 1-5")
    private Integer overallScore;

    @ApiModelProperty("服务质量评分 1-5")
    private Integer serviceScore;

    @ApiModelProperty("服务态度评分 1-5")
    private Integer attitudeScore;

    @ApiModelProperty("环境评分 1-5")
    private Integer environmentScore;

    @ApiModelProperty("准时评分 1-5")
    private Integer onTimeScore;

    @ApiModelProperty("评价内容")
    private String content;

    @ApiModelProperty("是否有图片 0否 1是")
    private Integer hasMedia;

    @ApiModelProperty("是否匿名 0否 1是")
    private Integer anonymousFlag;

    @ApiModelProperty("状态 VISIBLE/HIDDEN")
    private String status;

    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
