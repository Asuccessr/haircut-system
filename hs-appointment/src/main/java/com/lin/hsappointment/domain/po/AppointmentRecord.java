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

/**
 * 预约记录主表。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("appointment_record")
@ApiModel(value = "AppointmentRecord", description = "预约记录")
public class AppointmentRecord implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("预约ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("预约编号")
    private String appointmentNo;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("商家ID")
    private Long merchantId;

    @ApiModelProperty("服务ID")
    private Long serviceId;

    @ApiModelProperty("预约日期")
    private LocalDate appointmentDate;

    @ApiModelProperty("开始时间")
    private LocalDateTime startTime;

    @ApiModelProperty("结束时间")
    private LocalDateTime endTime;

    @ApiModelProperty("服务时长，单位分钟")
    private Integer duration;

    @ApiModelProperty("是否上门，0否 1是")
    private Integer isHomeService;

    @ApiModelProperty("用户地址ID")
    private Long addressId;

    @ApiModelProperty("地址快照")
    private String addressSnapshot;

    @ApiModelProperty("联系人")
    private String contactName;

    @ApiModelProperty("联系电话")
    private String contactPhone;

    @ApiModelProperty("用户备注")
    private String userRemark;

    @ApiModelProperty("商家备注")
    private String merchantRemark;

    @ApiModelProperty("预约状态")
    private String status;

    @ApiModelProperty("预约来源")
    private String source;

    @ApiModelProperty("取消方")
    private String cancelledBy;

    @ApiModelProperty("取消原因")
    private String cancelledReason;

    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
