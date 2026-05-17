package com.lin.coupon.domain.po;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.time.LocalDateTime;
import java.io.Serializable;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

/**
 * <p>
 * 优惠券状态流转日志表
 * </p>
 *
 * @author 霖
 * @since 2026-05-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("coupon_operation_log")
@ApiModel(value="CouponOperationLog对象", description="优惠券状态流转日志表")
public class CouponOperationLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "优惠券操作日志ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "用户优惠券ID")
    private Long userCouponId;

    @ApiModelProperty(value = "优惠券模板ID")
    private Long templateId;

    @ApiModelProperty(value = "用户ID")
    private Long userId;

    @ApiModelProperty(value = "关联订单号")
    private String orderNo;

    @ApiModelProperty(value = "操作类型 CLAIM LOCK CONSUME ROLLBACK EXPIRE")
    private String operationType;

    @ApiModelProperty(value = "操作前状态")
    private Integer beforeStatus;

    @ApiModelProperty(value = "操作后状态")
    private Integer afterStatus;

    @ApiModelProperty(value = "操作人类型 USER TRADE ADMIN SYSTEM")
    private String operatorType;

    @ApiModelProperty(value = "操作人ID")
    private Long operatorId;

    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createdAt;


}
