package com.lin.hscatalog.Controller;

import com.lin.hscatalog.domain.vo.InternalCatalogServiceVO;
import com.lin.hscatalog.response.ApiResponse;
import com.lin.hscatalog.service.IServiceInfoService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/catalog")
@RequiredArgsConstructor
@Api(tags = "目录服务内部接口")
public class InternalCatalogController {

    private final IServiceInfoService serviceInfoService;

    @GetMapping("/services/{serviceId}")
    @ApiOperation("预约模块查询服务快照")
    public ApiResponse<InternalCatalogServiceVO> getAppointmentService(@PathVariable Long serviceId) {
        // 内部接口只返回预约判断需要的字段，避免耦合用户端详情展示结构。
        return ApiResponse.success("获取成功", serviceInfoService.getAppointmentService(serviceId));
    }
}
