package com.lin.hsappointment.Controller;

import com.lin.hsappointment.domain.dto.AppointmentCancelDTO;
import com.lin.hsappointment.domain.dto.AppointmentCreateDTO;
import com.lin.hsappointment.domain.dto.AppointmentQueryDTO;
import com.lin.hsappointment.domain.dto.AppointmentRescheduleDTO;
import com.lin.hsappointment.domain.dto.AppointmentSlotQueryDTO;
import com.lin.hsappointment.domain.vo.AppointmentDetailVO;
import com.lin.hsappointment.domain.vo.AppointmentListItemVO;
import com.lin.hsappointment.domain.vo.AppointmentSlotVO;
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

import java.util.List;

@RestController
@RequestMapping("/appointments")
@RequiredArgsConstructor
@Api(tags = "用户端预约接口")
public class AppointmentRecordController {

    private final IAppointmentRecordService appointmentRecordService;

    @GetMapping("/slots")
    @ApiOperation("查询可预约时间段")
    public ApiResponse<List<AppointmentSlotVO>> getAvailableSlots(@Valid AppointmentSlotQueryDTO queryDTO) {
        // 用户端只展示当前仍可预约的空闲时间段。
        return ApiResponse.success("获取成功", appointmentRecordService.getAvailableSlots(queryDTO));
    }

    @PostMapping
    @ApiOperation("创建预约")
    public ApiResponse<AppointmentDetailVO> createAppointment(@Valid @RequestBody AppointmentCreateDTO request) {
        return ApiResponse.success("预约提交成功，等待商家确认", appointmentRecordService.createAppointment(request));
    }

    @GetMapping("/my")
    @ApiOperation("查询我的预约")
    public ApiResponse<PageResult<AppointmentListItemVO>> getMyAppointments(@Valid AppointmentQueryDTO queryDTO) {
        return ApiResponse.success("获取成功", appointmentRecordService.getMyAppointments(queryDTO));
    }

    @GetMapping("/{appointmentId}")
    @ApiOperation("查询预约详情")
    public ApiResponse<AppointmentDetailVO> getAppointmentDetail(@PathVariable Long appointmentId) {
        return ApiResponse.success("获取成功", appointmentRecordService.getUserAppointmentDetail(appointmentId));
    }

    @PostMapping("/{appointmentId}/cancel")
    @ApiOperation("用户取消预约")
    public ApiResponse<Void> cancelByUser(@PathVariable Long appointmentId,
                                          @Valid @RequestBody(required = false) AppointmentCancelDTO request) {
        appointmentRecordService.cancelByUser(appointmentId, request);
        return ApiResponse.success("取消成功", null);
    }

    @PostMapping("/{appointmentId}/reschedule")
    @ApiOperation("用户改约")
    public ApiResponse<AppointmentDetailVO> rescheduleByUser(@PathVariable Long appointmentId,
                                                             @Valid @RequestBody AppointmentRescheduleDTO request) {
        return ApiResponse.success("改约成功，等待商家重新确认",
                appointmentRecordService.rescheduleByUser(appointmentId, request));
    }
}
