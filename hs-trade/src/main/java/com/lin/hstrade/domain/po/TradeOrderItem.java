package com.lin.hstrade.domain.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 订单项表，保存服务和预约快照。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("trade_order_item")
@ApiModel(value = "TradeOrderItem", description = "交易订单项")
public class TradeOrderItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("订单项ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("订单ID")
    private Long orderId;

    @ApiModelProperty("服务ID")
    private Long serviceId;

    @ApiModelProperty("服务名称快照")
    private String serviceName;

    @ApiModelProperty("服务封面图快照")
    private String coverUrl;

    @ApiModelProperty("分类ID快照")
    private Long categoryId;

    @ApiModelProperty("服务单价快照")
    private BigDecimal price;

    @ApiModelProperty("服务时长快照")
    private Integer duration;

    @ApiModelProperty("数量")
    private Integer quantity;

    @ApiModelProperty("是否支持上门快照")
    private Integer supportHomeService;

    @ApiModelProperty("预约日期快照")
    private LocalDate appointmentDate;

    @ApiModelProperty("预约开始时间快照")
    private LocalDateTime startTime;

    @ApiModelProperty("预约结束时间快照")
    private LocalDateTime endTime;

    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;
}
