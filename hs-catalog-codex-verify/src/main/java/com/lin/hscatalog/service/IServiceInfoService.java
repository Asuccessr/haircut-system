package com.lin.hscatalog.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lin.hscatalog.domain.dto.ServiceCreateDTO;
import com.lin.hscatalog.domain.dto.ServiceQueryDTO;
import com.lin.hscatalog.domain.po.ServiceInfo;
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
}
