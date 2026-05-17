package com.lin.hsreview.domain.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 服务评分统计表。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("review_stat_service")
@ApiModel(value = "ReviewStatService", description = "服务评分统计表")
public class ReviewStatService implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("统计ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("服务ID")
    private Long serviceId;

    @ApiModelProperty("评价总数")
    private Integer reviewCount;

    @ApiModelProperty("平均分")
    private BigDecimal avgScore;

    @ApiModelProperty("1星数量")
    @TableField("score_1_count")
    private Integer score1Count;

    @ApiModelProperty("2星数量")
    @TableField("score_2_count")
    private Integer score2Count;

    @ApiModelProperty("3星数量")
    @TableField("score_3_count")
    private Integer score3Count;

    @ApiModelProperty("4星数量")
    @TableField("score_4_count")
    private Integer score4Count;

    @ApiModelProperty("5星数量")
    @TableField("score_5_count")
    private Integer score5Count;

    @ApiModelProperty("有图评价数")
    private Integer mediaReviewCount;

    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
