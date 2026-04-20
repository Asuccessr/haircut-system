package com.lin.hsappointment.service.impl;

import com.lin.hsappointment.domain.po.AppointmentOperationLog;
import com.lin.hsappointment.mapper.AppointmentOperationLogMapper;
import com.lin.hsappointment.service.IAppointmentOperationLogService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 预约操作日志表 服务实现类
 * </p>
 *
 * @author 霖
 * @since 2026-04-20
 */
@Service
public class AppointmentOperationLogServiceImpl extends ServiceImpl<AppointmentOperationLogMapper, AppointmentOperationLog> implements IAppointmentOperationLogService {

}
