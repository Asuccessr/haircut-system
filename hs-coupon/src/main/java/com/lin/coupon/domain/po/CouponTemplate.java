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
 * 优惠券模板表
 * </p>
 *
 * @author 霖
 * @since 2026-05-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("coupon_template")
@ApiModel(value="CouponTemplate对象", description="优惠券模板表")
public class CouponTemplate implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "优惠券模板ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty(value = "商家ID，0表示平台通用券")
    private Long merchantId;

    @ApiModelProperty(value = "优惠券标题")
    private String title;

    @ApiModelProperty(value = "优惠券类型 1满减券 2折扣券 3无门槛代金券")
    private Integer couponType;

    @ApiModelProperty(value = "使用门槛金额")
    private BigDecimal thresholdAmount;

    @ApiModelProperty(value = "减免金额")
    private BigDecimal discountAmount;

    @ApiModelProperty(value = "折扣率，范围0.10-0.99")
    private BigDecimal discountRate;

    @ApiModelProperty(value = "总库存，-1表示不限量")
    private Integer totalStock;

    @ApiModelProperty(value = "已领取数量")
    private Integer issuedStock;

    @ApiModelProperty(value = "已核销数量")
    private Integer usedStock;

    @ApiModelProperty(value = "每人限领数量，V1建议固定1")
    private Integer receiveLimitPerUser;

    @ApiModelProperty(value = "发放模式 NORMAL普通发放 SECKILL秒杀发放")
    private String issueMode;

    @ApiModelProperty(value = "有效期类型 1固定时间范围 2领取后固定天数")
    private Integer validType;

    @ApiModelProperty(value = "固定有效开始时间(valid_type=1)")
    private LocalDateTime startTime;

    @ApiModelProperty(value = "固定有效结束时间(valid_type=1)")
    private LocalDateTime endTime;

    @ApiModelProperty(value = "领取后有效天数(valid_type=2)")
    private Integer validDays;

    @ApiModelProperty(value = "发券开始时间，建议接口也补上")
    private LocalDateTime issueStartTime;

    @ApiModelProperty(value = "发券结束时间，建议接口也补上")
    private LocalDateTime issueEndTime;

    @ApiModelProperty(value = "模板状态 0未开始 1发放中 2已暂停 3已结束")
    private Integer status;

    @ApiModelProperty(value = "逻辑删除 0否 1是")
    private Integer deleted;

    @ApiModelProperty(value = "创建人")
    private Long createdBy;

    @ApiModelProperty(value = "更新人")
    private Long updatedBy;

    @ApiModelProperty(value = "创建时间")
    private LocalDateTime createdAt;

    @ApiModelProperty(value = "更新时间")
    private LocalDateTime updatedAt;


}
