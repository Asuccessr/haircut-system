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
 * 支付记录表。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("trade_payment_record")
@ApiModel(value = "TradePaymentRecord", description = "支付记录")
public class TradePaymentRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("支付记录ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("订单ID")
    private Long orderId;

    @ApiModelProperty("订单编号")
    private String orderNo;

    @ApiModelProperty("支付流水号")
    private String payNo;

    @ApiModelProperty("支付渠道")
    private String payChannel;

    @ApiModelProperty("支付状态")
    private String payStatus;

    @ApiModelProperty("支付金额")
    private BigDecimal payAmount;

    @ApiModelProperty("第三方交易号")
    private String thirdPartyTradeNo;

    @ApiModelProperty("客户端IP")
    private String clientIp;

    @ApiModelProperty("支付时间")
    private LocalDateTime payTime;

    @ApiModelProperty("回调时间")
    private LocalDateTime notifyTime;

    @ApiModelProperty("回调报文")
    private String notifyContent;

    @ApiModelProperty("失败原因")
    private String failReason;

    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
