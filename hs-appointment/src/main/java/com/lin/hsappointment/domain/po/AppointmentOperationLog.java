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
import java.time.LocalDateTime;

/**
 * 预约操作日志，用于追踪状态变化。
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("appointment_operation_log")
@ApiModel(value = "AppointmentOperationLog", description = "预约操作日志")
public class AppointmentOperationLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("操作日志ID")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("预约ID")
    private Long appointmentId;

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
