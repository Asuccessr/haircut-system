package com.lin.hscatalog.Controller;

import com.lin.hscatalog.domain.dto.ServiceCreateDTO;
import com.lin.hscatalog.domain.dto.ServiceDeleteDTO;
import com.lin.hscatalog.response.ApiResponse;
import com.lin.hscatalog.service.IServiceInfoService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/merchant/catalog")
@RequiredArgsConstructor
@Api(tags = "商家服务管理")
public class merchantCatalogController {
    private final IServiceInfoService serviceInfoService;

    @PostMapping("/add")
    @ApiOperation("添加服务")
    public ApiResponse<Void> addService(@RequestBody @Valid ServiceCreateDTO serviceCreateDTO) {
        serviceInfoService.addService(serviceCreateDTO);
        return ApiResponse.success("添加成功", null);
    }

    @DeleteMapping("/services/{serviceId}")
    @ApiOperation("按服务id删除服务")
    public ApiResponse<Void> deleteServiceById(@PathVariable Long serviceId) {
        serviceInfoService.deleteService(serviceId);
        return ApiResponse.success("删除成功", null);
    }

    @PostMapping("/delete")
    @ApiOperation("兼容旧版删除服务接口")
    public ApiResponse<Void> deleteService(@RequestBody @Valid ServiceDeleteDTO request) {
        // 旧接口内部统一转到按 serviceId 删除的新实现。
        serviceInfoService.deleteService(request.getServiceId());
        return ApiResponse.success("删除成功", null);
    }
}
