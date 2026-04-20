package com.lin.hsappointment.Controller;

import com.lin.hsappointment.domain.dto.ScheduleExceptionCreateDTO;
import com.lin.hsappointment.domain.vo.ScheduleExceptionVO;
import com.lin.hsappointment.response.ApiResponse;
import com.lin.hsappointment.service.IMerchantScheduleExceptionService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/merchant/schedules/exceptions")
@RequiredArgsConstructor
@Api(tags = "商户特殊排班")
public class MerchantScheduleExceptionController {

    private final IMerchantScheduleExceptionService scheduleExceptionService;

    @PostMapping
    @ApiOperation("新增特殊排班")
    public ApiResponse<ScheduleExceptionVO> createException(@Valid @RequestBody ScheduleExceptionCreateDTO request) {
        // 特殊日期会覆盖当天固定排班，例如休息日或临时营业。
        return ApiResponse.success("新增成功", scheduleExceptionService.createException(request));
    }

    @GetMapping
    @ApiOperation("查询特殊排班")
    public ApiResponse<List<ScheduleExceptionVO>> listExceptions(
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {
        return ApiResponse.success("获取成功", scheduleExceptionService.listCurrentMerchantExceptions(startDate, endDate));
    }
}
