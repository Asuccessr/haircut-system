package com.lin.hsappointment.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.hsappointment.domain.dto.ScheduleExceptionCreateDTO;
import com.lin.hsappointment.domain.po.MerchantScheduleException;
import com.lin.hsappointment.domain.vo.ScheduleExceptionVO;

import java.time.LocalDate;
import java.util.List;

public interface IMerchantScheduleExceptionService extends IService<MerchantScheduleException> {

    ScheduleExceptionVO createException(ScheduleExceptionCreateDTO request);

    List<ScheduleExceptionVO> listCurrentMerchantExceptions(LocalDate startDate, LocalDate endDate);
}
