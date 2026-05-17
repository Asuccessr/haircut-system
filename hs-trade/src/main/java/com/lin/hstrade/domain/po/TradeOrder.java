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
 * 交易订单主表。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("trade_order")
@ApiModel(value = "TradeOrder", description = "交易订单主表")
public class TradeOrder implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("订单ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("订单编号")
    private String orderNo;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("商家ID")
    private Long merchantId;

    @ApiModelProperty("预约ID")
    private Long appointmentId;

    @ApiModelProperty("订单总金额")
    private BigDecimal totalAmount;

    @ApiModelProperty("优惠金额")
    private BigDecimal discountAmount;

    @ApiModelProperty("应付金额")
    private BigDecimal payableAmount;

    @ApiModelProperty("实付金额")
    private BigDecimal paidAmount;

    @ApiModelProperty("订单状态")
    private String status;

    @ApiModelProperty("优惠券ID")
    private Long couponId;

    @ApiModelProperty("支付截止时间")
    private LocalDateTime payDeadline;

    @ApiModelProperty("用户备注")
    private String userRemark;

    @ApiModelProperty("取消原因")
    private String cancelledReason;

    @ApiModelProperty("取消方")
    private String cancelledBy;

    @ApiModelProperty("完成时间")
    private LocalDateTime completedTime;

    @ApiModelProperty("关闭时间")
    private LocalDateTime closedTime;

    @ApiModelProperty("逻辑删除，0否 1是")
    private Integer deleted;

    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
