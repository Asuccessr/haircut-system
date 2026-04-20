package com.lin.hsappointment.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lin.hsappointment.domain.dto.ScheduleExceptionCreateDTO;
import com.lin.hsappointment.domain.po.MerchantScheduleException;
import com.lin.hsappointment.domain.vo.ScheduleExceptionVO;
import com.lin.hsappointment.enums.ScheduleExceptionType;
import com.lin.hsappointment.enums.ScheduleStatus;
import com.lin.hsappointment.exception.AppointmentErrorCode;
import com.lin.hsappointment.mapper.MerchantScheduleExceptionMapper;
import com.lin.hsappointment.service.AppointmentAuthService;
import com.lin.hsappointment.service.IMerchantScheduleExceptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MerchantScheduleExceptionServiceImpl extends ServiceImpl<MerchantScheduleExceptionMapper, MerchantScheduleException> implements IMerchantScheduleExceptionService {

    private final AppointmentAuthService authService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ScheduleExceptionVO createException(ScheduleExceptionCreateDTO request) {
        Long merchantId = authService.requireCurrentMerchantId();
        ScheduleExceptionType exceptionType = parseType(request.getExceptionType());
        if (exceptionType != ScheduleExceptionType.CLOSED) {
            validateTimeRange(request.getStartTime(), request.getEndTime());
        }

        LocalDateTime now = LocalDateTime.now();
        MerchantScheduleException exception = new MerchantScheduleException()
                .setMerchantId(merchantId)
                .setScheduleDate(request.getScheduleDate())
                .setExceptionType(exceptionType.name())
                .setStartTime(request.getStartTime())
                .setEndTime(request.getEndTime())
                .setRemark(request.getRemark())
                .setStatus(ScheduleStatus.ENABLED.getCode())
                .setCreatedAt(now)
                .setUpdatedAt(now);
        if (!save(exception)) {
            throw AppointmentErrorCode.SAVE_FAILED.toException();
        }
        return toVO(exception);
    }

    @Override
    public List<ScheduleExceptionVO> listCurrentMerchantExceptions(LocalDate startDate, LocalDate endDate) {
        Long merchantId = authService.requireCurrentMerchantId();
        return lambdaQuery()
                .eq(MerchantScheduleException::getMerchantId, merchantId)
                .ge(startDate != null, MerchantScheduleException::getScheduleDate, startDate)
                .le(endDate != null, MerchantScheduleException::getScheduleDate, endDate)
                .orderByAsc(MerchantScheduleException::getScheduleDate)
                .list()
                .stream()
                .map(this::toVO)
                .collect(Collectors.toList());
    }

    private ScheduleExceptionType parseType(String value) {
        return Arrays.stream(ScheduleExceptionType.values())
                .filter(type -> type.name().equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> AppointmentErrorCode.SCHEDULE_INVALID.toException());
    }

    private void validateTimeRange(java.time.LocalTime startTime, java.time.LocalTime endTime) {
        if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
            throw AppointmentErrorCode.SCHEDULE_INVALID.toException();
        }
    }

    private ScheduleExceptionVO toVO(MerchantScheduleException exception) {
        return ScheduleExceptionVO.builder()
                .id(exception.getId())
                .merchantId(exception.getMerchantId())
                .scheduleDate(exception.getScheduleDate())
                .exceptionType(exception.getExceptionType())
                .startTime(exception.getStartTime())
                .endTime(exception.getEndTime())
                .remark(exception.getRemark())
                .status(exception.getStatus())
                .createdAt(exception.getCreatedAt())
                .updatedAt(exception.getUpdatedAt())
                .build();
    }
}
