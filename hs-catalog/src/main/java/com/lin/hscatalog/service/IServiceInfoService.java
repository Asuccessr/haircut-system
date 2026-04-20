package com.lin.hscatalog.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.hscatalog.domain.dto.AdminCatalogServiceQueryDTO;
import com.lin.hscatalog.domain.dto.AdminServiceAuditRemarkDTO;
import com.lin.hscatalog.domain.dto.ServiceCreateDTO;
import com.lin.hscatalog.domain.dto.ServiceQueryDTO;
import com.lin.hscatalog.domain.dto.ServiceUpdateDTO;
import com.lin.hscatalog.domain.po.ServiceInfo;
import com.lin.hscatalog.domain.vo.AdminCatalogServiceListItemVO;
import com.lin.hscatalog.domain.vo.InternalCatalogServiceVO;
import com.lin.hscatalog.domain.vo.MerchantServiceListItemVO;
import com.lin.hscatalog.domain.vo.ServiceDetailVO;
import com.lin.hscatalog.domain.vo.ServiceListItemVO;
import com.lin.hscatalog.response.PageResult;
import jakarta.validation.Valid;

/**
 * <p>
 * 服务主表 服务类
 * </p>
 *
 * @author 雨
 * @since 2026-04-16
 */
public interface IServiceInfoService extends IService<ServiceInfo> {
    void addService(@Valid ServiceCreateDTO serviceCreateDTO);

    void deleteService(Long serviceId);

    PageResult<ServiceListItemVO> getServiceList(@Valid ServiceQueryDTO queryDTO);

    ServiceDetailVO getServiceDetail(Long serviceId);

    PageResult<MerchantServiceListItemVO> getMerchantServiceList(Integer pageNum, Integer pageSize);

    void updateService(Long serviceId, @Valid ServiceUpdateDTO serviceUpdateDTO);

    void publishService(Long serviceId);

    void unpublishService(Long serviceId);

    PageResult<AdminCatalogServiceListItemVO> getAdminCatalogServices(@Valid AdminCatalogServiceQueryDTO queryDTO);

    void approveService(Long serviceId, @Valid AdminServiceAuditRemarkDTO request);

    void rejectService(Long serviceId, @Valid AdminServiceAuditRemarkDTO request);

    InternalCatalogServiceVO getAppointmentService(Long serviceId);
}
