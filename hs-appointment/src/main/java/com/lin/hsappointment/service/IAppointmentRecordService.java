package com.lin.hsappointment.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.hsappointment.domain.dto.AdminAppointmentQueryDTO;
import com.lin.hsappointment.domain.dto.AppointmentCancelDTO;
import com.lin.hsappointment.domain.dto.AppointmentCreateDTO;
import com.lin.hsappointment.domain.dto.AppointmentQueryDTO;
import com.lin.hsappointment.domain.dto.AppointmentRejectDTO;
import com.lin.hsappointment.domain.dto.AppointmentRescheduleDTO;
import com.lin.hsappointment.domain.dto.AppointmentSlotQueryDTO;
import com.lin.hsappointment.domain.dto.MerchantAppointmentQueryDTO;
import com.lin.hsappointment.domain.po.AppointmentRecord;
import com.lin.hsappointment.domain.vo.AppointmentDetailVO;
import com.lin.hsappointment.domain.vo.AppointmentListItemVO;
import com.lin.hsappointment.domain.vo.AppointmentSlotVO;
import com.lin.hsappointment.domain.vo.MerchantAppointmentListItemVO;
import com.lin.hsappointment.response.PageResult;

import java.util.List;

public interface IAppointmentRecordService extends IService<AppointmentRecord> {

    List<AppointmentSlotVO> getAvailableSlots(AppointmentSlotQueryDTO queryDTO);

    AppointmentDetailVO createAppointment(AppointmentCreateDTO request);

    PageResult<AppointmentListItemVO> getMyAppointments(AppointmentQueryDTO queryDTO);

    AppointmentDetailVO getUserAppointmentDetail(Long appointmentId);

    void cancelByUser(Long appointmentId, AppointmentCancelDTO request);

    AppointmentDetailVO rescheduleByUser(Long appointmentId, AppointmentRescheduleDTO request);

    PageResult<MerchantAppointmentListItemVO> getMerchantAppointments(MerchantAppointmentQueryDTO queryDTO);

    void confirmByMerchant(Long appointmentId);

    void rejectByMerchant(Long appointmentId, AppointmentRejectDTO request);

    void completeByMerchant(Long appointmentId);

    void noShowByMerchant(Long appointmentId);

    PageResult<AppointmentDetailVO> getAdminAppointments(AdminAppointmentQueryDTO queryDTO);

    void cancelByAdmin(Long appointmentId, AppointmentCancelDTO request);
}
