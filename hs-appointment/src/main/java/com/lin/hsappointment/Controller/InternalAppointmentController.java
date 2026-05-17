package com.lin.hsappointment.Controller;

import com.lin.hsappointment.domain.po.AppointmentRecord;
import com.lin.hsappointment.domain.vo.InternalAppointmentVO;
import com.lin.hsappointment.exception.AppointmentErrorCode;
import com.lin.hsappointment.response.ApiResponse;
import com.lin.hsappointment.service.IAppointmentRecordService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/appointments")
@RequiredArgsConstructor
@Api(tags = "预约内部接口")
public class InternalAppointmentController {

    private final IAppointmentRecordService appointmentRecordService;

    @GetMapping("/{appointmentId}")
    @ApiOperation("交易模块查询预约快照")
    public ApiResponse<InternalAppointmentVO> getAppointmentSnapshot(@PathVariable Long appointmentId) {
        AppointmentRecord record = appointmentRecordService.getById(appointmentId);
        if (record == null) {
            throw AppointmentErrorCode.APPOINTMENT_NOT_FOUND.toException();
        }
        // 内部接口只返回交易下单需要的预约快照字段。
        return ApiResponse.success("获取成功", InternalAppointmentVO.builder()
                .appointmentId(record.getId())
                .userId(record.getUserId())
                .merchantId(record.getMerchantId())
                .serviceId(record.getServiceId())
                .status(record.getStatus())
                .appointmentDate(record.getAppointmentDate())
                .startTime(record.getStartTime())
                .endTime(record.getEndTime())
                .build());
    }
}
