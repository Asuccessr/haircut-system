package com.lin.hsappointment.domain.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 商家指定日期的特殊排班。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("merchant_schedule_exception")
@ApiModel(value = "MerchantScheduleException", description = "商家排班例外")
public class MerchantScheduleException implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("排班例外ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("商家ID")
    private Long merchantId;

    @ApiModelProperty("特殊日期")
    private LocalDate scheduleDate;

    @ApiModelProperty("例外类型，CLOSED/OPEN/CUSTOM")
    private String exceptionType;

    @ApiModelProperty("开始时间")
    private LocalTime startTime;

    @ApiModelProperty("结束时间")
    private LocalTime endTime;

    @ApiModelProperty("备注")
    private String remark;

    @ApiModelProperty("状态，1有效 0无效")
    private Integer status;

    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
