package com.lin.hscatalog.Controller;

import com.lin.hscatalog.domain.dto.ServiceCreateDTO;
import com.lin.hscatalog.domain.dto.ServiceDeleteDTO;
import com.lin.hscatalog.domain.dto.ServiceUpdateDTO;
import com.lin.hscatalog.domain.vo.MerchantServiceListItemVO;
import com.lin.hscatalog.response.ApiResponse;
import com.lin.hscatalog.response.PageResult;
import com.lin.hscatalog.service.IServiceInfoService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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

    @GetMapping("/myService")
    @ApiOperation("获取商家自己的服务")
    public ApiResponse<PageResult<MerchantServiceListItemVO>> getServices(@RequestParam(defaultValue = "1") Integer pageNum,
                                                                          @RequestParam(defaultValue = "10") Integer pageSize) {
        PageResult<MerchantServiceListItemVO> merchantServiceList =serviceInfoService.getMerchantServiceList(pageNum, pageSize);
        return ApiResponse.success("获取成功", merchantServiceList);
    }

    @PutMapping("/update/{serviceId}")
    @ApiOperation("更新服务")
    public ApiResponse<Void> updateService(@PathVariable Long serviceId,@Valid ServiceUpdateDTO serviceUpdateDTO) {
        serviceInfoService.updateService(serviceId,serviceUpdateDTO);
        return ApiResponse.success("更新成功", null);
    }

    @PutMapping("/publishService/{serviceId}")
    @ApiOperation("上架服务")
    public ApiResponse<Void> publishService(@PathVariable Long serviceId) {
        serviceInfoService.publishService(serviceId);
        return ApiResponse.success("上架成功", null);
    }

    @PostMapping("/unpublishService/{serviceId}")
    @ApiOperation("下架服务")
    public ApiResponse<Void> unpublishService(@PathVariable Long serviceId) {
        serviceInfoService.unpublishService(serviceId);
        return ApiResponse.success("下架成功", null);
    }
}



