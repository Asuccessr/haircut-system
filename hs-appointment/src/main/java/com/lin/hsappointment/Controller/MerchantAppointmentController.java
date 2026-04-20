package com.lin.hsappointment.Controller;

import com.lin.hsappointment.domain.dto.AppointmentRejectDTO;
import com.lin.hsappointment.domain.dto.MerchantAppointmentQueryDTO;
import com.lin.hsappointment.domain.vo.MerchantAppointmentListItemVO;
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
@RequestMapping("/merchant/appointments")
@RequiredArgsConstructor
@Api(tags = "商户预约处理")
public class MerchantAppointmentController {

    private final IAppointmentRecordService appointmentRecordService;

    @GetMapping
    @ApiOperation("查询商户预约")
    public ApiResponse<PageResult<MerchantAppointmentListItemVO>> getMerchantAppointments(@Valid MerchantAppointmentQueryDTO queryDTO) {
        // 商户端只能查询当前登录商户名下的预约。
        return ApiResponse.success("获取成功", appointmentRecordService.getMerchantAppointments(queryDTO));
    }

    @PostMapping("/{appointmentId}/confirm")
    @ApiOperation("商户确认预约")
    public ApiResponse<Void> confirm(@PathVariable Long appointmentId) {
        appointmentRecordService.confirmByMerchant(appointmentId);
        return ApiResponse.success("确认成功", null);
    }

    @PostMapping("/{appointmentId}/reject")
    @ApiOperation("商户拒绝预约")
    public ApiResponse<Void> reject(@PathVariable Long appointmentId,
                                    @Valid @RequestBody(required = false) AppointmentRejectDTO request) {
        appointmentRecordService.rejectByMerchant(appointmentId, request);
        return ApiResponse.success("拒绝成功", null);
    }

    @PostMapping("/{appointmentId}/complete")
    @ApiOperation("商户完成预约")
    public ApiResponse<Void> complete(@PathVariable Long appointmentId) {
        appointmentRecordService.completeByMerchant(appointmentId);
        return ApiResponse.success("操作成功", null);
    }

    @PostMapping("/{appointmentId}/no-show")
    @ApiOperation("标记用户爽约")
    public ApiResponse<Void> noShow(@PathVariable Long appointmentId) {
        appointmentRecordService.noShowByMerchant(appointmentId);
        return ApiResponse.success("操作成功", null);
    }
}
