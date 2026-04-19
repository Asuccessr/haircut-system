package com.lin.hscatalog.Controller;

import com.lin.hscatalog.domain.dto.AdminCatalogServiceQueryDTO;
import com.lin.hscatalog.domain.dto.AdminServiceAuditRemarkDTO;
import com.lin.hscatalog.domain.vo.AdminCatalogServiceListItemVO;
import com.lin.hscatalog.response.ApiResponse;
import com.lin.hscatalog.response.PageResult;
import com.lin.hscatalog.service.IServiceInfoService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端服务审核接口
 */
@Validated
@RestController
@RequestMapping("/admin/catalogServices")
@RequiredArgsConstructor
@Api(tags = "管理端服务审核")
public class AdminCatalogController {

    private final IServiceInfoService serviceInfoService;

    /**
     * 管理端分页查看待审核或历史审核服务。
     */
    @GetMapping
    @ApiOperation("查询服务审核列表")
    public ApiResponse<PageResult<AdminCatalogServiceListItemVO>> list(@Valid AdminCatalogServiceQueryDTO queryDTO) {
        return ApiResponse.success("获取成功", serviceInfoService.getAdminCatalogServices(queryDTO));
    }

    /**
     * 审核通过后仅改变审核状态，不自动上架。
     */
    @PostMapping("/{serviceId}/approve")
    @ApiOperation("审核通过")
    public ApiResponse<Void> approve(@PathVariable Long serviceId, @Valid @RequestBody AdminServiceAuditRemarkDTO request) {
        serviceInfoService.approveService(serviceId, request);
        return ApiResponse.success("审核通过成功", null);
    }

    /**
     * 审核拒绝时记录备注，方便后续查看驳回原因。
     */
    @PostMapping("/{serviceId}/reject")
    @ApiOperation("审核拒绝")
    public ApiResponse<Void> reject(@PathVariable Long serviceId, @Valid @RequestBody AdminServiceAuditRemarkDTO request) {
        serviceInfoService.rejectService(serviceId, request);
        return ApiResponse.success("审核拒绝成功", null);
    }
}
