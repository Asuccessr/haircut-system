package com.lin.hsappointment.Controller;

import com.lin.hsappointment.domain.dto.AdminAppointmentQueryDTO;
import com.lin.hsappointment.domain.dto.AppointmentCancelDTO;
import com.lin.hsappointment.domain.vo.AppointmentDetailVO;
import com.lin.hsappointment.response.ApiResponse;
import com.lin.hsappointment.response.PageResult;
import com.lin.hsappointment.service.IAppointmentRecordService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/appointments")
@RequiredArgsConstructor
@Api(tags = "管理端预约管理")
public class AdminAppointmentController {

    private final IAppointmentRecordService appointmentRecordService;

    @GetMapping
    @ApiOperation("分页查询全平台预约")
    public ApiResponse<PageResult<AppointmentDetailVO>> getAdminAppointments(@Valid AdminAppointmentQueryDTO queryDTO) {
        // 管理端接口会校验 ADMIN 角色，避免普通用户越权查询全平台数据。
        return ApiResponse.success("获取成功", appointmentRecordService.getAdminAppointments(queryDTO));
    }

    @PostMapping("/{appointmentId}/cancel")
    @ApiOperation("管理员取消预约")
    public ApiResponse<Void> cancelByAdmin(@PathVariable Long appointmentId,
                                           @Valid @RequestBody(required = false) AppointmentCancelDTO request) {
        appointmentRecordService.cancelByAdmin(appointmentId, request);
        return ApiResponse.success("取消成功", null);
    }
}
