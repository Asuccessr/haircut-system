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
import java.time.LocalDateTime;

/**
 * 订单操作日志表。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("trade_order_log")
@ApiModel(value = "TradeOrderLog", description = "订单操作日志")
public class TradeOrderLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("订单日志ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("订单ID")
    private Long orderId;

    @ApiModelProperty("订单编号")
    private String orderNo;

    @ApiModelProperty("操作人ID")
    private Long operatorId;

    @ApiModelProperty("操作人类型")
    private String operatorType;

    @ApiModelProperty("操作动作")
    private String action;

    @ApiModelProperty("操作前状态")
    private String beforeStatus;

    @ApiModelProperty("操作后状态")
    private String afterStatus;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;
}
