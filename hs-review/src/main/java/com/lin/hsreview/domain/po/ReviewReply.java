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
 * 商家回复表。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("review_reply")
@ApiModel(value = "ReviewReply", description = "商家回复表")
public class ReviewReply implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("回复ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("评价ID")
    private Long reviewId;

    @ApiModelProperty("商家ID")
    private Long merchantId;

    @ApiModelProperty("回复内容")
    private String content;

    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
