package com.lin.hscatalog.Controller;

import com.lin.hscatalog.domain.dto.ServiceQueryDTO;
import com.lin.hscatalog.domain.vo.ServiceCategoryVO;
import com.lin.hscatalog.domain.vo.ServiceDetailVO;
import com.lin.hscatalog.domain.vo.ServiceListItemVO;
import com.lin.hscatalog.response.ApiResponse;
import com.lin.hscatalog.response.PageResult;
import com.lin.hscatalog.service.IServiceCategoryService;
import com.lin.hscatalog.service.IServiceInfoService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/catalog")
@RequiredArgsConstructor
@Api(tags = "用户服务接口")
public class catalogController {
    private final IServiceCategoryService serviceCategoryService;
    private final IServiceInfoService serviceInfoService;

    @ApiOperation("获取服务分类")
    @GetMapping("/categories")
    public ApiResponse<List<ServiceCategoryVO>> getServiceCategory() {
        List<ServiceCategoryVO> serviceCategoryVO1 = serviceCategoryService.getServiceCategory();
        return ApiResponse.success("获取成功", serviceCategoryVO1);
    }

    @GetMapping({"/service", "/services"})
    @ApiOperation("查询服务列表")
    public ApiResponse<PageResult<ServiceListItemVO>> getServiceList(@Valid ServiceQueryDTO queryDTO) {
        // 用户端只返回已审核且已发布的服务。
        PageResult<ServiceListItemVO> pageResult = serviceInfoService.getServiceList(queryDTO);
        // 分页结果统一转换为前端可直接消费的结构。
        return ApiResponse.success("获取成功", pageResult);
    }

    @GetMapping("/services/{serviceId}")
    @ApiOperation("通过id查询服务详情")
    public ApiResponse<ServiceDetailVO> getServiceDetail(@PathVariable Long serviceId) {
        ServiceDetailVO serviceDetailVO = serviceInfoService.getServiceDetail(serviceId);
        return ApiResponse.success("获取成功", serviceDetailVO);
    }
}
