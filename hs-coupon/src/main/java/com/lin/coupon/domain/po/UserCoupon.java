package com.lin.coupon.domain.po;

import java.math.BigDecimal;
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
 * 用户优惠券实例表
 * </p>
 *
 * @author 霖
 * @since 2026-05-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("user_coupon")
@ApiModel(value="UserCoupon对象", description="用户优惠券实例表")
public class UserCoupon implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "用户优惠券ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "用户ID")
    private Long userId;

    @ApiModelProperty(value = "优惠券模板ID")
    private Long templateId;

    @ApiModelProperty(value = "商家ID，冗余字段便于查询")
    private Long merchantId;

    @ApiModelProperty(value = "优惠券标题快照")
    private String title;

    @ApiModelProperty(value = "优惠券类型 1满减券 2折扣券 3无门槛代金券")
    private Integer couponType;

    @ApiModelProperty(value = "使用门槛金额快照")
    private BigDecimal thresholdAmount;

    @ApiModelProperty(value = "减免金额快照")
    private BigDecimal discountAmount;

    @ApiModelProperty(value = "折扣率快照")
    private BigDecimal discountRate;

    @ApiModelProperty(value = "券实例生效开始时间")
    private LocalDateTime validStartTime;

    @ApiModelProperty(value = "券实例生效结束时间")
    private LocalDateTime validEndTime;

    @ApiModelProperty(value = "券状态 0未使用 1锁定中 2已使用 3已过期")
    private Integer status;

    @ApiModelProperty(value = "关联订单号，锁定/核销时记录")
    private String orderNo;

    @ApiModelProperty(value = "锁定时间")
    private LocalDateTime lockedAt;

    @ApiModelProperty(value = "核销时间")
    private LocalDateTime usedAt;

    @ApiModelProperty(value = "过期时间")
    private LocalDateTime expiredAt;

    @ApiModelProperty(value = "来源 USER_CLAIM SYSTEM_GRANT ADMIN_GRANT")
    private String source;

    @ApiModelProperty(value = "乐观锁版本号")
    private Integer version;

    @ApiModelProperty(value = "领取时间")
    private LocalDateTime createdAt;

    @ApiModelProperty(value = "更新时间")
    private LocalDateTime updatedAt;


}
