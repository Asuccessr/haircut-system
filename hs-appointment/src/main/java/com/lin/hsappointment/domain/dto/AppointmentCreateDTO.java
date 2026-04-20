package com.lin.hsappointment.domain.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class AppointmentCreateDTO {

    @NotNull(message = "服务ID不能为空")
    private Long serviceId;

    @NotNull(message = "预约日期不能为空")
    @FutureOrPresent(message = "预约日期不能早于今天")
    private LocalDate appointmentDate;

    @NotNull(message = "开始时间不能为空")
    private LocalTime startTime;

    private Integer isHomeService = 0;

    private Long addressId;

    @Size(max = 500, message = "地址快照不能超过500个字符")
    private String addressSnapshot;

    @Size(max = 50, message = "联系人不能超过50个字符")
    private String contactName;

    @Pattern(regexp = "^$|^1[3-9]\\d{9}$", message = "联系电话格式不正确")
    private String contactPhone;

    @Size(max = 255, message = "用户备注不能超过255个字符")
    private String userRemark;
}
