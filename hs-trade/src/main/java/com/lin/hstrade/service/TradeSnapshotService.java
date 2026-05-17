package com.lin.hstrade.service;

import com.lin.hstrade.client.AppointmentClient;
import com.lin.hstrade.client.CatalogClient;
import com.lin.hstrade.client.dto.AppointmentDTO;
import com.lin.hstrade.client.dto.CatalogServiceDTO;
import com.lin.hstrade.exception.TradeErrorCode;
import com.lin.hstrade.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * 负责远程拉取预约/服务数据并校验是否允许交易。
 */
@Service
@RequiredArgsConstructor
public class TradeSnapshotService {

    private static final String APPOINTMENT_CONFIRMED = "CONFIRMED";
    private static final String AUDIT_APPROVED = "APPROVED";
    private static final String PUBLISH_PUBLISHED = "PUBLISHED";

    private final AppointmentClient appointmentClient;
    private final CatalogClient catalogClient;

    public TradeSnapshot buildTradeSnapshot(Long userId, Long appointmentId) {
        AppointmentDTO appointment = requireAppointment(appointmentId);
        if (!Objects.equals(appointment.getUserId(), userId)) {
            throw TradeErrorCode.ORDER_FORBIDDEN.toException();
        }
        if (!APPOINTMENT_CONFIRMED.equals(appointment.getStatus())) {
            throw TradeErrorCode.APPOINTMENT_NOT_TRADABLE.toException();
        }

        CatalogServiceDTO service = requireService(appointment.getServiceId());
        if (!Objects.equals(service.getMerchantId(), appointment.getMerchantId())) {
            throw TradeErrorCode.SERVICE_NOT_AVAILABLE.toException();
        }
        if (!AUDIT_APPROVED.equals(service.getAuditStatus()) || !PUBLISH_PUBLISHED.equals(service.getPublishStatus())) {
            throw TradeErrorCode.SERVICE_NOT_AVAILABLE.toException();
        }
        return new TradeSnapshot(appointment, service);
    }

    private AppointmentDTO requireAppointment(Long appointmentId) {
        ApiResponse<AppointmentDTO> response = appointmentClient.getAppointment(appointmentId);
        if (response == null || response.getData() == null) {
            throw TradeErrorCode.REMOTE_SERVICE_ERROR.toException();
        }
        return response.getData();
    }

    private CatalogServiceDTO requireService(Long serviceId) {
        ApiResponse<CatalogServiceDTO> response = catalogClient.getServiceDetail(serviceId);
        if (response == null || response.getData() == null) {
            throw TradeErrorCode.REMOTE_SERVICE_ERROR.toException();
        }
        CatalogServiceDTO service = response.getData();
        if (service.getPrice() == null || service.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw TradeErrorCode.SERVICE_NOT_AVAILABLE.toException();
        }
        return service;
    }
}
