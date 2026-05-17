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
import java.time.LocalDateTime;

/**
 * 退款记录表。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("trade_refund_record")
@ApiModel(value = "TradeRefundRecord", description = "退款记录")
public class TradeRefundRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("退款记录ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("订单ID")
    private Long orderId;

    @ApiModelProperty("订单编号")
    private String orderNo;

    @ApiModelProperty("退款流水号")
    private String refundNo;

    @ApiModelProperty("退款金额")
    private BigDecimal refundAmount;

    @ApiModelProperty("退款状态")
    private String refundStatus;

    @ApiModelProperty("退款原因")
    private String refundReason;

    @ApiModelProperty("第三方退款号")
    private String thirdPartyRefundNo;

    @ApiModelProperty("申请方")
    private String applyBy;

    @ApiModelProperty("退款完成时间")
    private LocalDateTime refundTime;

    @ApiModelProperty("失败原因")
    private String failReason;

    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
